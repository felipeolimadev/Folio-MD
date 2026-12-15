package com.felipeserver.nous_readitlater

import android.app.Application
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.data.ArticleRepository
import com.felipeserver.nous_readitlater.processing.KleadProcessor
import com.felipeserver.nous_readitlater.sync.DriveSyncSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ReaderApplication : Application() {
    internal val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val articleRepository: ArticleRepository by lazy {
        ArticleRepository(
            context = this,
            dao = ArticleDatabase.get(this).articleDao(),
            processors = listOf(KleadProcessor()),
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) ReaderMarkdownCache.clear()
    }

    override fun onCreate() {
        super.onCreate()
        backgroundScope.launch {
            articleRepository.observeSyncAccount().collectLatest { accountId ->
                if (accountId == null) return@collectLatest
                if (DriveSyncSession.read(this@ReaderApplication)?.id == accountId) {
                    DriveSyncSession.schedule(this@ReaderApplication, accountId)
                }
                articleRepository.observeNewestPendingRevision(accountId).collectLatest { revision ->
                    if (revision != null) {
                        delay(1_000)
                        if (DriveSyncSession.read(this@ReaderApplication)?.id == accountId) {
                            DriveSyncSession.enqueueNow(this@ReaderApplication, accountId)
                        }
                    }
                }
            }
        }
    }
}
