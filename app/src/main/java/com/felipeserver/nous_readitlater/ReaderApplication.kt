package com.felipeserver.nous_readitlater

import android.app.Application
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.data.ArticleRepository
import com.felipeserver.nous_readitlater.data.CaptureQueueScheduler
import com.felipeserver.nous_readitlater.data.CaptureFailureAlerts
import com.felipeserver.nous_readitlater.data.SavedArticle
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.CancellationException
import com.felipeserver.nous_readitlater.processing.KleadProcessor
import com.felipeserver.nous_readitlater.sync.DriveSyncSession
import com.felipeserver.nous_readitlater.sync.DriveBindingCoordinator
import com.felipeserver.nous_readitlater.sync.OfflineMediaScheduler
import com.felipeserver.nous_readitlater.data.SourceKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ReaderApplication : Application() {
    internal val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    internal var activeReaderSpeech: ReaderSpeechState? = null
        private set

    internal fun readerSpeechFor(articleId: String?): ReaderSpeechState? =
        activeReaderSpeech?.takeIf { it.articleId == articleId && !it.isDisposed }

    internal fun activateReaderSpeech(state: ReaderSpeechState) {
        if (activeReaderSpeech !== state) activeReaderSpeech?.stopForReplacement()
        activeReaderSpeech = state
        ReaderSpeechPlaybackService.start(this)
    }

    internal fun updateReaderSpeech(state: ReaderSpeechState) {
        if (activeReaderSpeech === state) ReaderSpeechPlaybackService.update(this)
    }

    internal fun releaseReaderSpeech(state: ReaderSpeechState, stopService: Boolean = true) {
        if (activeReaderSpeech !== state) return
        activeReaderSpeech = null
        if (stopService) ReaderSpeechPlaybackService.stop(this)
    }

    private val readerPrewarm = Channel<SavedArticle>(2, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val articleRepository: ArticleRepository by lazy {
        ArticleRepository(
            context = this,
            dao = ArticleDatabase.get(this).articleDao(),
            processors = listOf(KleadProcessor()),
            onArticleCaptured = { article ->
                readerPrewarm.trySend(article)
                if (article.sourceKind == SourceKind.LINK) backgroundScope.launch(Dispatchers.IO) {
                    try { OfflineMediaScheduler(this@ReaderApplication).enqueue(article.id) }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { /* journal is recovered periodically */ }
                }
            },
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) ReaderMarkdownCache.clear()
    }

    override fun onCreate() {
        super.onCreate()
        backgroundScope.launch(Dispatchers.IO) {
            try {
                CaptureQueueScheduler(this@ReaderApplication).recover()
                CaptureFailureAlerts.refresh(this@ReaderApplication)
                OfflineMediaScheduler(this@ReaderApplication).recover()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) { /* retry on next launch; journal is untouched */ }
        }
        backgroundScope.launch(Dispatchers.Default) {
            for (article in readerPrewarm) {
                try {
                    prepareReaderDocument(this@ReaderApplication, article.id, article.primaryMarkdown, article.title, article.author)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) { /* reader will retry on demand */ }
            }
        }
        backgroundScope.launch {
            try {
                DriveBindingCoordinator.reconcile(this@ReaderApplication, articleRepository)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Fail closed: no sync scheduling after failed reconciliation.
                return@launch
            }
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
