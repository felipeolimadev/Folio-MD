package com.felipeserver.nous_readitlater.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.TimeUnit

data class DriveAccount(val id: String, val email: String)
data class DriveDownloadProgress(val total: Int?, val completed: Int)

/** Stores account identity only. OAuth tokens are deliberately never persisted by the app. */
object DriveSyncSession {
    private const val PREFS = "drive_sync_session"
    private const val KEY_SUBJECT = "subject"
    private const val KEY_EMAIL = "email"
    private const val UNIQUE_WORK = "nous_drive_sync"
    private const val FOLLOW_UP_QUEUED_PREFIX = "follow_up_queued:"
    private const val DOWNLOAD_TOTAL_PREFIX = "download_total:"
    private const val DOWNLOAD_COMPLETED_PREFIX = "download_completed:"
    private val enqueueLock = Any()
    private val runningAccount = MutableStateFlow<String?>(null)

    fun observeSyncStatus(context: Context): Flow<String?> {
        val app = context.applicationContext
        return runningAccount.map { accountId ->
            "syncing".takeIf { accountId != null && accountId == read(app)?.id }
        }.distinctUntilChanged()
    }

    internal fun markRunning(accountId: String, running: Boolean) {
        if (running) runningAccount.value = accountId else runningAccount.compareAndSet(accountId, null)
    }

    fun read(context: Context): DriveAccount? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_SUBJECT, null)?.takeIf(String::isNotBlank) ?: return null
        val email = prefs.getString(KEY_EMAIL, null)?.takeIf(String::isNotBlank) ?: return null
        return DriveAccount(id, email)
    }

    fun status(context: Context, accountId: String): Pair<String?, String?> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(statusKey(accountId), null) to prefs.getString(errorKey(accountId), null)
    }
    fun downloadProgress(context: Context, accountId: String): DriveDownloadProgress? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val completed = prefs.getInt(downloadCompletedKey(accountId), -1)
        if (completed < 0) return null
        val total = prefs.getInt(downloadTotalKey(accountId), -1).takeIf { it >= 0 }
        return DriveDownloadProgress(total, completed)
    }

    fun status(context: Context): Pair<String?, String?> = read(context)?.let { status(context, it.id) } ?: (null to null)

    fun needsConsent(context: Context, accountId: String): Boolean = status(context, accountId).first == "needs_consent"

    fun activate(context: Context, signIn: GoogleSignIn): DriveAccount {
        return activate(context, DriveAccount(signIn.subject, signIn.email))
    }

    fun activate(context: Context, account: DriveAccount): DriveAccount {
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SUBJECT, account.id).putString(KEY_EMAIL, account.email)
            .putString(statusKey(account.id), "scheduled").remove(errorKey(account.id)).commit()) {
            "Não foi possível persistir a sessão de sincronização."
        }
        schedule(context, account.id)
        return account
    }

    internal fun markStatus(context: Context, accountId: String, status: String, error: String? = null) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(statusKey(accountId), status).putString(errorKey(accountId), error).apply()
    }
    internal fun markDownloadProgress(context: Context, accountId: String, progress: DriveDownloadProgress) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(downloadCompletedKey(accountId), progress.completed)
            .putInt(downloadTotalKey(accountId), progress.total ?: -1)
            .apply()
    }

    fun disconnect(context: Context) {
        val activeId = read(context)?.id
        activeId?.let { markRunning(it, false) }
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().commit()) {
            "Não foi possível persistir a desconexão da sessão."
        }
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK)
        activeId?.let { WorkManager.getInstance(context).cancelUniqueWork(oneShotName(it)) }
    }

    fun schedule(context: Context, accountId: String = read(context)?.id.orEmpty()) {
        if (accountId.isBlank()) return
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request = PeriodicWorkRequestBuilder<DriveSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setInputData(androidx.work.workDataOf(
                DriveSyncWorker.INPUT_ACCOUNT_ID to accountId,
                // A periodic run also repairs a stale latch if the process died
                // between persisting it and WorkManager committing the one-shot.
                DriveSyncWorker.INPUT_CLEAR_FOLLOW_UP_LATCH to true,
            ))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK, ExistingPeriodicWorkPolicy.UPDATE, request,
        )
        enqueueNow(context, accountId)
    }

    fun enqueueNow(context: Context, accountId: String? = read(context)?.id) {
        val id = accountId?.takeIf(String::isNotBlank) ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val latchKey = followUpQueuedKey(id)
        // WorkManager KEEP drops requests while the unique work is RUNNING. Persist a
        // single queued follow-up instead; further writes coalesce until it starts.
        val shouldEnqueue = synchronized(enqueueLock) {
            if (prefs.getBoolean(latchKey, false)) {
                false
            } else {
                check(prefs.edit().putBoolean(latchKey, true).commit()) {
                    "Could not persist Drive sync follow-up state"
                }
                true
            }
        }
        if (!shouldEnqueue) return

        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request = androidx.work.OneTimeWorkRequestBuilder<DriveSyncWorker>()
            .setConstraints(constraints)
            .setInputData(androidx.work.workDataOf(
                DriveSyncWorker.INPUT_ACCOUNT_ID to id,
                DriveSyncWorker.INPUT_CLEAR_FOLLOW_UP_LATCH to true,
            ))
            .build()
        try {
            WorkManager.getInstance(context).enqueueUniqueWork(
                oneShotName(id), androidx.work.ExistingWorkPolicy.APPEND_OR_REPLACE, request,
            )
        } catch (error: Exception) {
            synchronized(enqueueLock) {
                prefs.edit().putBoolean(latchKey, false).commit()
            }
            throw error
        }
    }

    internal fun markOneShotStarted(context: Context, accountId: String) {
        synchronized(enqueueLock) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(followUpQueuedKey(accountId), false).commit()
        }
    }

    private fun oneShotName(accountId: String) = "$UNIQUE_WORK:now:$accountId"
    private fun followUpQueuedKey(accountId: String) = "$FOLLOW_UP_QUEUED_PREFIX$accountId"
    private fun statusKey(accountId: String) = "status:$accountId"
    private fun errorKey(accountId: String) = "error:$accountId"
    private fun downloadTotalKey(accountId: String) = "$DOWNLOAD_TOTAL_PREFIX$accountId"
    private fun downloadCompletedKey(accountId: String) = "$DOWNLOAD_COMPLETED_PREFIX$accountId"
}

class DriveSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val accountId = inputData.getString(INPUT_ACCOUNT_ID) ?: return Result.failure()
        if (inputData.getBoolean(INPUT_CLEAR_FOLLOW_UP_LATCH, false)) {
            DriveSyncSession.markOneShotStarted(applicationContext, accountId)
        }
        if (DriveSyncSession.read(applicationContext)?.id != accountId) return Result.failure()
        val repository = (applicationContext as com.felipeserver.nous_readitlater.ReaderApplication).articleRepository
        return try {
            DriveWorkerMutex.mutex.withLock {
                val currentAccount = DriveSyncSession.read(applicationContext)
                    ?.takeIf { it.id == accountId } ?: return Result.failure()
                if (repository.currentSyncAccount() != accountId) return Result.failure()
                DriveSyncSession.markDownloadProgress(applicationContext, accountId, DriveDownloadProgress(null, 0))
                DriveSyncSession.markStatus(applicationContext, accountId, "syncing")
                val auth = DriveAuthorization.authorize(applicationContext, currentAccount)
                // Authorization may suspend while the user disconnects or switches accounts.
                if (DriveSyncSession.read(applicationContext) != currentAccount ||
                    repository.currentSyncAccount() != accountId) {
                    return Result.failure()
                }
                val granted = auth as? DriveAuthorizationResult.Granted ?: run {
                    DriveSyncSession.markStatus(applicationContext, accountId, "needs_consent")
                    return Result.failure(androidx.work.workDataOf("authorizationRequired" to true))
                }
                DriveSyncSession.markRunning(accountId, true)
                try {
                    DriveSyncEngine(
                        applicationContext,
                        currentAccount.id,
                        DriveApi(granted.accessToken),
                        onDownloadProgress = { progress -> DriveSyncSession.markDownloadProgress(applicationContext, accountId, progress) },
                    ).sync()
                } finally {
                    DriveSyncSession.markRunning(accountId, false)
                }
                if (DriveSyncSession.read(applicationContext) == currentAccount &&
                    repository.currentSyncAccount() == accountId) {
                    DriveSyncSession.markStatus(applicationContext, accountId, "ready")
                }
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            if (DriveSyncSession.read(applicationContext)?.id != accountId ||
                repository.currentSyncAccount() != accountId) return Result.failure()
            val failure = DriveWorkerFailurePolicy.classify(e)
            DriveSyncSession.markStatus(applicationContext, accountId, failure.status, "FOLIO-SYNC-" + failure.code)
            if (failure.retry) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val INPUT_ACCOUNT_ID = "driveAccountId"
        const val INPUT_CLEAR_FOLLOW_UP_LATCH = "clearDriveSyncFollowUpLatch"
    }
}

private object DriveWorkerMutex { val mutex = Mutex() }
