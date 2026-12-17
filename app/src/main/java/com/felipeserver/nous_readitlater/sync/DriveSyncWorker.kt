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
    private const val KEY_GENERATION = "generation"
    private const val LEGACY_FOLLOW_UP_QUEUED_PREFIX = "follow_up_queued:"
    private const val UNIQUE_WORK = "nous_drive_sync"
    private const val FOLLOW_UP_QUEUED_PREFIX = "follow_up_queued:"
    private const val DOWNLOAD_TOTAL_PREFIX = "download_total:"
    private const val DOWNLOAD_COMPLETED_PREFIX = "download_completed:"
    private val enqueueLock = Any()
    private val runningSession = MutableStateFlow<DriveSessionIdentity?>(null)

    fun observeSyncStatus(context: Context): Flow<String?> {
        val app = context.applicationContext
        return runningSession.map { running ->
            "syncing".takeIf { running != null && running == identity(app) }
        }.distinctUntilChanged()
    }

    internal fun markRunning(accountId: String, generation: Long, running: Boolean) {
        val identity = DriveSessionIdentity(accountId, generation)
        if (running) runningSession.value = identity else runningSession.compareAndSet(identity, null)
    }

    internal fun generation(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_GENERATION, 0L)
            .also { check(it >= 0L) { "Invalid Drive session generation" } }

    internal fun identity(context: Context): DriveSessionIdentity? =
        read(context)?.let { DriveSessionIdentity(it.id, generation(context)) }

    internal fun isCurrent(context: Context, accountId: String, generation: Long): Boolean =
        identity(context)?.matches(accountId, generation) == true

    fun read(context: Context): DriveAccount? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_SUBJECT, null)?.takeIf(String::isNotBlank) ?: return null
        val email = prefs.getString(KEY_EMAIL, null)?.takeIf(String::isNotBlank) ?: return null
        return DriveAccount(id, email)
    }

    fun status(context: Context, accountId: String): Pair<String?, String?> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(statusGenerationKey(accountId), -1L) != generation(context)) return null to null
        return prefs.getString(statusKey(accountId), null) to prefs.getString(errorKey(accountId), null)
    }
    fun downloadProgress(context: Context, accountId: String): DriveDownloadProgress? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(progressGenerationKey(accountId), -1L) != generation(context)) return null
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
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val nextGeneration = DriveSessionGeneration.next(prefs.getLong(KEY_GENERATION, 0L))
        runningSession.value = null
        check(prefs.edit().putLong(KEY_GENERATION, nextGeneration)
            .putString(KEY_SUBJECT, account.id).putString(KEY_EMAIL, account.email)
            .putString(statusKey(account.id), "scheduled")
            .putLong(statusGenerationKey(account.id), nextGeneration)
            .remove(errorKey(account.id)).commit()) {
            "Não foi possível persistir a sessão de sincronização."
        }
        schedule(context, account.id, nextGeneration)
        return account
    }

    internal fun markStatus(
        context: Context, accountId: String, generation: Long, status: String, error: String? = null,
    ) {
        if (!isCurrent(context, accountId, generation)) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(statusKey(accountId), status).putLong(statusGenerationKey(accountId), generation)
            .putString(errorKey(accountId), error).apply()
    }
    internal fun markDownloadProgress(
        context: Context, accountId: String, generation: Long, progress: DriveDownloadProgress,
    ) {
        if (!isCurrent(context, accountId, generation)) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(downloadCompletedKey(accountId), progress.completed)
            .putInt(downloadTotalKey(accountId), progress.total ?: -1)
            .putLong(progressGenerationKey(accountId), generation)
            .apply()
    }

    fun disconnect(context: Context) {
        val activeId = read(context)?.id
        val previousGeneration = generation(context)
        activeId?.let { markRunning(it, previousGeneration, false) }
        val nextGeneration = DriveSessionGeneration.next(previousGeneration)
        runningSession.value = null
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear()
            .putLong(KEY_GENERATION, nextGeneration).commit()) {
            "Não foi possível persistir a desconexão da sessão."
        }
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK)
        activeId?.let { WorkManager.getInstance(context).cancelUniqueWork(oneShotName(it, previousGeneration)) }
    }

    fun schedule(
        context: Context, accountId: String = read(context)?.id.orEmpty(),
        sessionGeneration: Long = generation(context),
    ) {
        if (accountId.isBlank() || !isCurrent(context, accountId, sessionGeneration)) return
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request = PeriodicWorkRequestBuilder<DriveSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setInputData(androidx.work.workDataOf(
                DriveSyncWorker.INPUT_ACCOUNT_ID to accountId,
                DriveSyncWorker.INPUT_SESSION_GENERATION to sessionGeneration,
                // A periodic run also repairs a stale latch if the process died
                // between persisting it and WorkManager committing the one-shot.
                DriveSyncWorker.INPUT_CLEAR_FOLLOW_UP_LATCH to true,
            ))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK, ExistingPeriodicWorkPolicy.UPDATE, request,
        )
        enqueueNow(context, accountId, sessionGeneration)
    }

    fun enqueueNow(
        context: Context, accountId: String? = read(context)?.id,
        sessionGeneration: Long = generation(context),
    ) {
        val id = accountId?.takeIf(String::isNotBlank) ?: return
        if (!isCurrent(context, id, sessionGeneration)) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val latchKey = followUpQueuedKey(id, sessionGeneration)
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
                DriveSyncWorker.INPUT_SESSION_GENERATION to sessionGeneration,
                DriveSyncWorker.INPUT_CLEAR_FOLLOW_UP_LATCH to true,
            ))
            .build()
        try {
            WorkManager.getInstance(context).enqueueUniqueWork(
                oneShotName(id, sessionGeneration), androidx.work.ExistingWorkPolicy.APPEND_OR_REPLACE, request,
            )
        } catch (error: Exception) {
            synchronized(enqueueLock) {
                prefs.edit().putBoolean(latchKey, false).commit()
            }
            throw error
        }
    }

    internal fun markOneShotStarted(context: Context, accountId: String, generation: Long) {
        synchronized(enqueueLock) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(followUpQueuedKey(accountId, generation), false).commit()
        }
    }

    internal fun clearLegacyOneShotLatch(context: Context, accountId: String) {
        synchronized(enqueueLock) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove(LEGACY_FOLLOW_UP_QUEUED_PREFIX + accountId).commit()
        }
    }

    private fun oneShotName(accountId: String, generation: Long) = "$UNIQUE_WORK:now:$accountId:$generation"
    private fun followUpQueuedKey(accountId: String, generation: Long) = "$FOLLOW_UP_QUEUED_PREFIX$accountId:$generation"
    private fun statusKey(accountId: String) = "status:$accountId"
    private fun statusGenerationKey(accountId: String) = "status_generation:$accountId"
    private fun progressGenerationKey(accountId: String) = "progress_generation:$accountId"
    private fun errorKey(accountId: String) = "error:$accountId"
    private fun downloadTotalKey(accountId: String) = "$DOWNLOAD_TOTAL_PREFIX$accountId"
    private fun downloadCompletedKey(accountId: String) = "$DOWNLOAD_COMPLETED_PREFIX$accountId"
}

class DriveSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val accountId = inputData.getString(INPUT_ACCOUNT_ID) ?: return Result.failure()
        val sessionGeneration = inputData.getLong(INPUT_SESSION_GENERATION, -1L)
        if (sessionGeneration < 0L) {
            // A pre-generation WorkManager request cannot prove that it belongs to
            // the current incarnation of an account. Fail closed and let startup
            // scheduling replace it with a generation-bound request.
            DriveSyncSession.clearLegacyOneShotLatch(applicationContext, accountId)
            return Result.failure()
        }
        if (inputData.getBoolean(INPUT_CLEAR_FOLLOW_UP_LATCH, false)) {
            DriveSyncSession.markOneShotStarted(applicationContext, accountId, sessionGeneration)
        }
        val repository = (applicationContext as com.felipeserver.nous_readitlater.ReaderApplication).articleRepository
        fun isCurrent(): Boolean =
            DriveSyncSession.isCurrent(applicationContext, accountId, sessionGeneration) &&
                repository.currentSyncAccount() == accountId
        if (!isCurrent()) return Result.failure()
        return try {
            DriveWorkerMutex.mutex.withLock {
                if (!isCurrent()) return Result.failure()
                val currentAccount = DriveSyncSession.read(applicationContext)
                    ?.takeIf { it.id == accountId } ?: return Result.failure()
                DriveSyncSession.markDownloadProgress(applicationContext, accountId, sessionGeneration,
                    DriveDownloadProgress(null, 0))
                DriveSyncSession.markStatus(applicationContext, accountId, sessionGeneration, "syncing")
                val auth = DriveAuthorization.authorize(applicationContext, currentAccount)
                // Authorization can suspend while the user disconnects or reconnects
                // the same account. Account ID alone is not a session identity.
                if (!isCurrent()) return Result.failure()
                val granted = auth as? DriveAuthorizationResult.Granted ?: run {
                    DriveSyncSession.markStatus(applicationContext, accountId, sessionGeneration, "needs_consent")
                    return Result.failure(androidx.work.workDataOf("authorizationRequired" to true))
                }
                DriveSyncSession.markRunning(accountId, sessionGeneration, true)
                try {
                    DriveSyncEngine(
                        applicationContext,
                        currentAccount.id,
                        DriveApi(granted.accessToken),
                        onDownloadProgress = { progress ->
                            DriveSyncSession.markDownloadProgress(applicationContext, accountId, sessionGeneration, progress)
                        },
                        isSessionCurrent = { isCurrent() },
                        sessionGeneration = sessionGeneration,
                    ).sync()
                } finally {
                    DriveSyncSession.markRunning(accountId, sessionGeneration, false)
                }
                if (isCurrent()) DriveSyncSession.markStatus(applicationContext, accountId, sessionGeneration, "ready")
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            if (!isCurrent()) return Result.failure()
            val failure = DriveWorkerFailurePolicy.classify(e)
            DriveSyncSession.markStatus(applicationContext, accountId, sessionGeneration,
                failure.status, "FOLIO-SYNC-" + failure.code)
            if (failure.retry) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val INPUT_ACCOUNT_ID = "driveAccountId"
        const val INPUT_SESSION_GENERATION = "driveSessionGeneration"
        const val INPUT_CLEAR_FOLLOW_UP_LATCH = "clearDriveSyncFollowUpLatch"
    }
}

private object DriveWorkerMutex { val mutex = Mutex() }
