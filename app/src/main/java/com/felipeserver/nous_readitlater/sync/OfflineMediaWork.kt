package com.felipeserver.nous_readitlater.sync

import android.content.Context
import androidx.room.*
import androidx.work.*
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.data.ArticleEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@Entity(tableName = "offline_media_jobs",
    foreignKeys = [ForeignKey(entity = ArticleEntity::class, parentColumns = ["id"],
        childColumns = ["articleId"], onDelete = ForeignKey.CASCADE)])
data class OfflineMediaJob(
    @PrimaryKey val articleId: String,
    val status: String = "pending",
    val eligible: Int = 0,
    val present: Int = 0,
)

@Dao
interface OfflineMediaDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(job: OfflineMediaJob): Long

    @Query("SELECT articleId FROM offline_media_jobs WHERE status = 'pending' AND articleId > :after ORDER BY articleId LIMIT :limit")
    suspend fun pending(after: String, limit: Int): List<String>

    @Query("SELECT * FROM offline_media_jobs WHERE articleId = :id")
    suspend fun get(id: String): OfflineMediaJob?

    @Query("UPDATE offline_media_jobs SET status = :status, eligible = :eligible, present = :present WHERE articleId = :id AND status = 'pending'")
    suspend fun finish(id: String, status: String, eligible: Int, present: Int): Int
}

internal class OfflineMediaScheduler(context: Context) {
    private val app = context.applicationContext

    suspend fun recover() = withContext(Dispatchers.IO) {
        val dao = ArticleDatabase.get(app).offlineMediaDao()
        var after = ""
        while (true) {
            val ids = dao.pending(after, 50)
            if (ids.isEmpty()) break
            for (id in ids) enqueue(id)
            after = ids.last()
        }
    }

    suspend fun enqueue(id: String) = withContext(Dispatchers.IO) {
        val request = OneTimeWorkRequestBuilder<OfflineMediaWorker>()
            .setInputData(workDataOf("articleId" to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork("folio:offline-media:$id",
            ExistingWorkPolicy.KEEP, request).result.get()
        Unit
    }
}

internal const val OFFLINE_MEDIA_MAX_ROUNDS = 3

internal class OfflineMediaProcessor(
    private val db: ArticleDatabase,
    private val capture: OfflineImageCapture,
) {
    /** True only while a bounded WorkManager retry remains necessary. */
    suspend fun run(id: String, round: Int): Boolean {
        require(round >= 0)
        val dao = db.offlineMediaDao()
        val job = dao.get(id) ?: return false
        if (job.status != "pending") return false
        if (round >= OFFLINE_MEDIA_MAX_ROUNDS) {
            // A worker can be stopped by changing constraints or process death.
            // Do not issue another network round once its attempt budget is exhausted.
            dao.finish(id, "partial", job.eligible, job.present)
            return false
        }
        val article = db.articleDao().getArticle(id) ?: return false
        val report = capture.prepare(id, article.primaryMarkdown, round)
        val complete = report.eligible == report.present
        val retry = !complete && round + 1 < OFFLINE_MEDIA_MAX_ROUNDS
        // Counts cover eligible inline images only. The article text was committed
        // independently; a partial media result never rolls it back.
        val status = if (complete) "eligible_done" else if (retry) "pending" else "partial"
        return dao.finish(id, status, report.eligible, report.present) == 1 && retry
    }
}

class OfflineMediaWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString("articleId") ?: return Result.failure()
        return try {
            val retry = OfflineMediaProcessor(ArticleDatabase.get(applicationContext),
                OfflineImageCapture(SyncMediaStore(applicationContext))).run(id, runAttemptCount)
            if (retry) Result.retry() else Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (runAttemptCount + 1 < OFFLINE_MEDIA_MAX_ROUNDS) Result.retry() else {
                val dao = ArticleDatabase.get(applicationContext).offlineMediaDao()
                dao.get(id)?.let { dao.finish(id, "partial", it.eligible, it.present) }
                Result.failure()
            }
        }
    }
}
