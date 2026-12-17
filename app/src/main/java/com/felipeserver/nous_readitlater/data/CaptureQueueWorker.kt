package com.felipeserver.nous_readitlater.data

import android.content.Context
import androidx.work.*
import com.felipeserver.nous_readitlater.ReaderApplication
import com.felipeserver.nous_readitlater.sync.OfflineMediaScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Repair the gap between the Room journal and WorkManager's own database.
 * Fetch only IDs in bounded pages, then inspect one payload at a time.
 */
internal class CaptureQueueDispatcher(
    private val dao: CaptureQueueDao,
    private val schedule: suspend (String, Boolean) -> Unit,
) {
    suspend fun dispatch(id: String) {
        val entry = dao.get(id) ?: return
        if (CaptureStage.fromStatus(entry.status) == null) return
        val payload = entry.payload ?: return
        val requiresNetwork = !entry.selectedText && SharedInputParser.parse(payload)?.kind == SourceKind.LINK
        schedule(id, requiresNetwork)
    }

    suspend fun repair(pageSize: Int = 50) {
        require(pageSize in 1..100)
        var after = ""
        while (true) {
            val ids = dao.recoverableIdsAfter(after, pageSize)
            if (ids.isEmpty()) return
            for (id in ids) dispatch(id)
            after = ids.last()
        }
    }
}

internal class CaptureQueueScheduler(context: Context) {
    private val app = context.applicationContext
    private val dao get() = ArticleDatabase.get(app).captureQueueDao()
    private val manager get() = WorkManager.getInstance(app)

    private fun dispatcher(policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP) = CaptureQueueDispatcher(dao) { id, needsNetwork ->
        val request = OneTimeWorkRequestBuilder<CaptureQueueWorker>()
            .setInputData(workDataOf(CaptureQueueWorker.INPUT_ID to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(
                if (needsNetwork) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED,
            ).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, CaptureQueueRetry.BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        withContext(Dispatchers.IO) {
            manager.enqueueUniqueWork(workName(id), policy, request).result.get()
        }
    }

    // Ensure a persisted recovery trigger exists before accepting new payloads.
    private suspend fun ensureRepair() = withContext(Dispatchers.IO) {
        val request = PeriodicWorkRequestBuilder<CaptureQueueRepairWorker>(15, TimeUnit.MINUTES).build()
        manager.enqueueUniquePeriodicWork(REPAIR_WORK, ExistingPeriodicWorkPolicy.KEEP, request).result.get()
    }

    suspend fun enqueue(raw: String, id: String, selectedText: Boolean = false): String {
        ensureRepair()
        val accepted = CaptureQueue(dao).enqueue(raw, id, selectedText)
        dispatchBestEffort(accepted)
        return accepted
    }

    suspend fun enqueueBatch(raw: String, batchId: String): Int {
        ensureRepair()
        // All rows commit before the first dispatch; recovery covers any
        // interrupted dispatch. Existing terminal rows are never reopened.
        val ids = CaptureQueue(dao).enqueueBatch(raw, batchId)
        ids.forEach { dispatchBestEffort(it) }
        return ids.size
    }

    suspend fun retry(id: String) {
        ensureRepair()
        if (dao.retry(id) == 1) {
            CaptureFailureAlerts.refresh(app)
            dispatchBestEffort(id, ExistingWorkPolicy.REPLACE)
        }
    }

    suspend fun cancel(id: String) {
        // Invalidate the lease first; even a non-cooperative network call
        // cannot commit an article after the cancellation transaction wins.
        if (dao.cancel(id) == 1) {
            CaptureFailureAlerts.refresh(app)
            withContext(Dispatchers.IO) {
                manager.cancelUniqueWork(workName(id)).result.get()
            }
        }
    }

    private suspend fun dispatchBestEffort(id: String, policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP) {
        try {
            dispatcher(policy).dispatch(id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The durable journal remains authoritative; periodic repair
            // and the next application start can re-dispatch the item.
        }
    }

    suspend fun recover() {
        ensureRepair()
        repairPending()
    }

    suspend fun repairPending() = dispatcher().repair()

    companion object {
        private const val REPAIR_WORK = "folio:capture:repair"
        internal fun workName(id: String) = "folio:capture:item:$id"
    }
}

class CaptureQueueWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // Outstanding requests from test/folio-roadmap used a different key.
        // The reconciled journal and lease still decide whether work is needed.
        val id = inputData.getString(INPUT_ID) ?: inputData.getString("capture_id") ?: return Result.failure()
        val application = applicationContext as ReaderApplication
        val status = application.articleRepository.captureQueued(id, retryTransient = true)?.status
        if (status == "failed") CaptureFailureAlerts.refresh(application)
        return when {
            CaptureStage.fromStatus(status) != null -> Result.retry()
            status == "failed" -> Result.failure()
            // Missing/cancelled/already saved rows require no further work.
            else -> Result.success()
        }
    }

    companion object { internal const val INPUT_ID = "captureId" }
}

class CaptureQueueRepairWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            CaptureQueueScheduler(applicationContext).repairPending()
            CaptureFailureAlerts.refresh(applicationContext)
            (applicationContext as ReaderApplication).articleRepository.cleanupSnapshots()
            OfflineMediaScheduler(applicationContext).recover()
            com.felipeserver.nous_readitlater.sync.cleanupOfflineMedia(
                ArticleDatabase.get(applicationContext),
                com.felipeserver.nous_readitlater.sync.SyncMediaStore(applicationContext),
            )
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
