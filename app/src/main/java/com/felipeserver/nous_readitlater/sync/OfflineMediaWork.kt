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

internal class OfflineMediaProcessor(
    private val db: ArticleDatabase,
    private val capture: OfflineImageCapture,
) {
    suspend fun run(id: String) {
        val job = db.offlineMediaDao().get(id) ?: return
        if (job.status != "pending") return
        val article = db.articleDao().getArticle(id) ?: return
        val report = capture.prepare(id, article.primaryMarkdown)
        // Never label the entire article offline-ready. Counts cover eligible images only.
        val status = if (report.eligible == report.present) "eligible_done" else "partial"
        db.offlineMediaDao().finish(id, status, report.eligible, report.present)
    }
}

class OfflineMediaWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString("articleId") ?: return Result.failure()
        return try {
            OfflineMediaProcessor(ArticleDatabase.get(applicationContext),
                OfflineImageCapture(SyncMediaStore(applicationContext))).run(id)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (runAttemptCount < 2) Result.retry() else {
                ArticleDatabase.get(applicationContext).offlineMediaDao().finish(id, "partial", 0, 0)
                Result.failure()
            }
        }
    }
}
