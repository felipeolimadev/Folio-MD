package com.felipeserver.nous_readitlater.sync

import android.content.Context
import androidx.room.*
import androidx.work.*
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.data.ArticleEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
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

data class OfflineMediaSummary(
    val articleId: String,
    val title: String,
    val eligible: Int,
    val present: Int,
)

@Dao
interface OfflineMediaDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(job: OfflineMediaJob): Long

    @Query("SELECT articleId FROM offline_media_jobs WHERE status = 'pending' AND articleId > :after ORDER BY articleId LIMIT :limit")
    suspend fun pending(after: String, limit: Int): List<String>

    @Query("SELECT articleId FROM offline_media_jobs WHERE articleId > :after ORDER BY articleId LIMIT :limit")
    suspend fun articleIdsAfter(after: String, limit: Int): List<String>


    @Query("SELECT * FROM offline_media_jobs WHERE articleId = :id")
    suspend fun get(id: String): OfflineMediaJob?

    @Query("SELECT * FROM offline_media_jobs WHERE articleId = :id")
    fun observeJob(id: String): Flow<OfflineMediaJob?>


    @Query("SELECT COUNT(*) FROM offline_media_jobs WHERE status = 'partial'")
    fun observePartialCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM offline_media_jobs WHERE status = 'pending'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT m.articleId, a.title, m.eligible, m.present FROM offline_media_jobs m JOIN articles a ON a.id = m.articleId WHERE m.status = 'partial' ORDER BY m.articleId LIMIT :limit OFFSET :offset")
    fun observePartial(limit: Int, offset: Int): Flow<List<OfflineMediaSummary>>

    // Explicit retry only; keep counts and never reopen a pending or completed job.
    @Query("UPDATE offline_media_jobs SET status = 'pending' WHERE articleId = :id AND status = 'partial'")
    suspend fun reopenPartial(id: String): Int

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

    /** Accept a new bounded round only after the previous unique work has finished.
     * The journal is authoritative; if dispatch is interrupted, recover() will
     * enqueue the durable pending row later.
     */
    suspend fun retryPartial(id: String): Boolean = withContext(Dispatchers.IO) {
        val manager = WorkManager.getInstance(app)
        if (manager.getWorkInfosForUniqueWork(workName(id)).get().any { !it.state.isFinished }) {
            return@withContext false
        }
        val dao = ArticleDatabase.get(app).offlineMediaDao()
        if (dao.reopenPartial(id) != 1) return@withContext false
        try {
            enqueue(id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Pending request is persisted; startup/periodic recovery will dispatch.
        }
        true
    }

    private fun workName(id: String) = "folio:offline-media:$id"

    suspend fun enqueue(id: String) = withContext(Dispatchers.IO) {
        val request = OneTimeWorkRequestBuilder<OfflineMediaWorker>()
            .setInputData(workDataOf("articleId" to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork(workName(id),
            ExistingWorkPolicy.KEEP, request).result.get()
        Unit
    }
}

/** The DB -> filesystem lock order is shared with guarded capture writes. */
internal suspend fun cleanupOfflineMedia(db: ArticleDatabase, store: SyncMediaStore): Int =
    db.withTransaction { store.cleanupOrphans(db.articleDao().mediaArticleIds()) }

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
        val report = capture.prepare(
            id, article.primaryMarkdown, round, baseUrl = article.url,
        ) { articleId, image ->
            db.withTransaction {
                val current = db.articleDao().getArticle(articleId)
                if (current == null || current.primaryMarkdown != article.primaryMarkdown || current.url != article.url ||
                    dao.get(articleId)?.status != "pending") false
                else capture.persistImage(articleId, image)
            }
        }
        return db.withTransaction {
            val current = db.articleDao().getArticle(id) ?: return@withTransaction false
            if (dao.get(id)?.status != "pending") return@withTransaction false
            // Reprocessing can replace the markdown during I/O. Never certify
            // the old reference counts against new content.
            if (current.primaryMarkdown != article.primaryMarkdown) {
                val retry = round + 1 < OFFLINE_MEDIA_MAX_ROUNDS
                dao.finish(id, if (retry) "pending" else "partial", 0, 0)
                return@withTransaction retry
            }
            val complete = report.eligible == report.present
            val retry = !complete && round + 1 < OFFLINE_MEDIA_MAX_ROUNDS
            val status = if (complete) "eligible_done" else if (retry) "pending" else "partial"
            dao.finish(id, status, report.eligible, report.present) == 1 && retry
        }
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
