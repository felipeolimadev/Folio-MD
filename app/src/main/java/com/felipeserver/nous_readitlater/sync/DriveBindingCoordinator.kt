package com.felipeserver.nous_readitlater.sync

import android.content.Context
import com.felipeserver.nous_readitlater.data.ArticleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Preferences and Room cannot share a disk transaction. Serialize transitions
 * and fail closed on a split binding instead of assuming consent after a crash.
 * Pending outboxes and the local library are deliberately never cleared.
 */
internal class DriveBindingTransition(
    private val readSession: () -> DriveAccount?,
    private val readBinding: () -> String?,
    private val readGeneration: () -> Long,
    private val bind: suspend (String) -> Unit,
    private val unbind: suspend (String) -> Unit,
    private val activate: (DriveAccount) -> Unit,
    private val schedule: (String) -> Unit,
    private val clearSession: () -> Unit,
) {
    private val mutex = Mutex()

    private suspend fun reconcileLocked(): DriveAccount? {
        val session = readSession()
        val binding = readBinding()
        if (session?.id == binding) return session
        binding?.let { unbind(it) }
        clearSession()
        return null
    }

    suspend fun reconcile(): DriveAccount? = mutex.withLock { reconcileLocked() }

    suspend fun beginAuthorization(account: DriveAccount, attemptId: String): DriveConsentAttempt = mutex.withLock {
        val current = reconcileLocked()
        check(current == null || current.id == account.id) {
            "Desconecte a conta atual antes de conectar outra."
        }
        DriveConsentAttempt(attemptId, account, current?.id, readGeneration())
    }

    suspend fun completeAuthorization(attempt: DriveConsentAttempt, callbackId: String): DriveAccount = mutex.withLock {
        val current = reconcileLocked()
        check(attempt.isCurrent(callbackId, current?.id, readGeneration())) {
            "A sessão mudou durante a autorização. Inicie a conexão novamente."
        }
        if (current?.id == attempt.account.id) {
            schedule(current.id)
            current
        } else {
            check(current == null) { "A conta ativa mudou durante a autorização." }
            bind(attempt.account.id)
            activate(attempt.account)
            attempt.account
        }
    }

    suspend fun disconnect(accountId: String) = mutex.withLock {
        val current = reconcileLocked()
        if (current?.id != accountId) return@withLock
        unbind(accountId)
        clearSession()
    }
}

internal object DriveBindingCoordinator {
    private val mutex = Mutex()

    private fun transition(context: Context, repository: ArticleRepository): DriveBindingTransition {
        val app = context.applicationContext
        return DriveBindingTransition(
            readSession = { DriveSyncSession.read(app) },
            readBinding = repository::currentSyncAccount,
            readGeneration = { DriveSyncSession.generation(app) },
            bind = repository::beginSync,
            unbind = repository::disconnectSync,
            activate = { DriveSyncSession.activate(app, it) },
            schedule = { DriveSyncSession.schedule(app, it) },
            clearSession = { DriveSyncSession.disconnect(app) },
        )
    }

    suspend fun reconcile(context: Context, repository: ArticleRepository): DriveAccount? =
        withContext(Dispatchers.IO) { mutex.withLock { transition(context, repository).reconcile() } }

    suspend fun beginAuthorization(
        context: Context, repository: ArticleRepository, account: DriveAccount, attemptId: String,
    ): DriveConsentAttempt = withContext(Dispatchers.IO) {
        mutex.withLock { transition(context, repository).beginAuthorization(account, attemptId) }
    }

    suspend fun completeAuthorization(
        context: Context, repository: ArticleRepository, attempt: DriveConsentAttempt, callbackId: String,
    ): DriveAccount = withContext(Dispatchers.IO) {
        mutex.withLock { transition(context, repository).completeAuthorization(attempt, callbackId) }
    }

    suspend fun disconnect(context: Context, repository: ArticleRepository, accountId: String) =
        withContext(Dispatchers.IO) { mutex.withLock { transition(context, repository).disconnect(accountId) } }
}
