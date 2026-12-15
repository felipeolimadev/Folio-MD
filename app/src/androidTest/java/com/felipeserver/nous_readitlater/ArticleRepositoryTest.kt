package com.felipeserver.nous_readitlater

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.data.ArticleRepository
import com.felipeserver.nous_readitlater.data.FetchedHtml
import com.felipeserver.nous_readitlater.data.HtmlFetcher
import com.felipeserver.nous_readitlater.data.ProcessingOutput
import com.felipeserver.nous_readitlater.data.ProcessingResultEntity
import com.felipeserver.nous_readitlater.data.ProcessorId
import com.felipeserver.nous_readitlater.processing.ArticleProcessor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ArticleRepositoryTest {
    @Test
    fun sharedTextIsStoredAsMarkdownWithoutFetchingOrRunningProcessors() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val receivedHtml = mutableListOf<String>()
        val repository = ArticleRepository(
            context = context,
            dao = database.articleDao(),
            processors = listOf(RecordingProcessor(ProcessorId.KLEAD, receivedHtml)),
            fetcher = object : HtmlFetcher {
                override suspend fun fetch(url: String): FetchedHtml = error("plain text must not be fetched")
            },
            database = database,
            syncPreferences = testPreferences(context),
        )

        var articleId: String? = null
        try {
            articleId = repository.captureSharedContent("## Anotações\n\nTexto para ler depois.")
            val article = database.articleDao().getArticle(articleId)

            assertEquals("## Anotações\n\nTexto para ler depois.", article?.primaryMarkdown)
            assertEquals("text", article?.sourceKind)
            assertEquals(null, article?.snapshotFile)
            assertTrue(receivedHtml.isEmpty())
        } finally {
            articleId?.let { repository.delete(it) }
            database.close()
        }
    }

    @Test
    fun bothResultsCanBeStoredSelectedAndReprocessedFromTheLocalSnapshot() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val receivedHtml = mutableListOf<String>()
        val processors = listOf(
            RecordingProcessor(ProcessorId.KLEAD, receivedHtml),
            RecordingProcessor(ProcessorId.READABILITY_XBERG, receivedHtml),
        )
        val repository = ArticleRepository(
            context = context,
            dao = database.articleDao(),
            processors = processors,
            fetcher = object : HtmlFetcher {
                override suspend fun fetch(url: String) = FetchedHtml(
                    "<html><body><article><h1>Offline</h1><p>Snapshot body</p></article></body></html>",
                    url,
                )
            },
            database = database,
            syncPreferences = testPreferences(context),
        )

        var articleId: String? = null
        try {
            val savedId = repository.captureSharedContent("https://example.com/article")
            articleId = savedId
            val savedArticle = database.articleDao().getArticle(savedId)
            val klead = database.articleDao().getResult(savedId, ProcessorId.KLEAD.storedValue)
            val second = database.articleDao().getResult(savedId, ProcessorId.READABILITY_XBERG.storedValue)
            assertNotNull(savedArticle?.snapshotFile)
            assertNotNull(klead?.markdown)
            assertNotNull(second?.markdown)
            assertEquals("https://example.com/article", savedArticle?.url)

            repository.selectPrimary(savedId, ProcessorId.READABILITY_XBERG.storedValue)
            repository.reprocess(savedId, ProcessorId.KLEAD)

            assertEquals(3, receivedHtml.size)
            assertTrue(receivedHtml.all { it.contains("Snapshot body") })
            assertEquals("# ${ProcessorId.READABILITY_XBERG.displayName}\n\nSnapshot body", database.articleDao().getArticle(savedId)?.primaryMarkdown)
            assertEquals(ProcessorId.READABILITY_XBERG.storedValue, database.articleDao().getArticle(savedId)?.primaryProcessor)
        } finally {
            articleId?.let { repository.delete(it) }
            database.close()
        }
    }

    @Test
    fun failedReprocessingPreservesThePreviousVariantAndPrimaryContent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val processor = RecordingProcessor(ProcessorId.KLEAD, mutableListOf())
        val repository = ArticleRepository(
            context = context,
            dao = database.articleDao(),
            processors = listOf(processor),
            fetcher = object : HtmlFetcher {
                override suspend fun fetch(url: String) = FetchedHtml("<article>Saved snapshot</article>", url)
            },
            database = database,
            syncPreferences = testPreferences(context),
        )

        var articleId: String? = null
        try {
            articleId = repository.captureSharedContent("https://example.com/article")
            val primaryBefore = database.articleDao().getArticle(articleId)?.primaryMarkdown
            val resultBefore = database.articleDao().getResult(articleId, ProcessorId.KLEAD.storedValue)?.markdown
            processor.shouldFail = true

            val failure = runCatching { repository.reprocess(articleId, ProcessorId.KLEAD) }
            val resultAfter = database.articleDao().getResult(articleId, ProcessorId.KLEAD.storedValue)

            assertTrue(failure.isFailure)
            assertEquals(resultBefore, resultAfter?.markdown)
            assertNotNull(resultAfter?.lastError)
            assertEquals(primaryBefore, database.articleDao().getArticle(articleId)?.primaryMarkdown)
        } finally {
            articleId?.let { repository.delete(it) }
            database.close()
        }
    }

    @Test
    fun syncOutboxKeepsAccountScopedInitialArticleAndReadingProgress() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "sync-progress-${UUID.randomUUID()}.db"
        var database = Room.databaseBuilder(context, ArticleDatabase::class.java, databaseName).build()
        val account = "test-${UUID.randomUUID()}"
        val preferences = testPreferences(context)
        var repository = ArticleRepository(context, database.articleDao(), emptyList(), database = database, syncPreferences = preferences)
        var articleId: String? = null
        try {
            articleId = repository.captureSharedContent("Durable progress")
            repository.beginSync(account)
            val initial = repository.readPendingSync(account).filter { it.articleId == articleId }
            assertTrue(initial.any { it.fields["primaryMarkdown"] == "Durable progress" })
            repository.acknowledgeSync(account, initial.map { it.operationId })

            val openedAt = 1_800_000_000_000L
            repository.setReadingProgress(articleId, .42f, openedAt)
            val saved = database.articleDao().getArticle(articleId)
            val progressChange = repository.readPendingSync(account).single { it.articleId == articleId }
            assertEquals(.42f, saved?.readProgress ?: 0f, .001f)
            assertEquals(openedAt, saved?.lastOpenedAt)
            assertEquals("0.42", progressChange.fields["readProgress"])
            assertEquals(openedAt.toString(), progressChange.fields["lastOpenedAt"])
            assertFalse(repository.readPendingSync("other-account").any { it.articleId == articleId })
            database.close()
            database = Room.databaseBuilder(context, ArticleDatabase::class.java, databaseName).build()
            repository = ArticleRepository(context, database.articleDao(), emptyList(), database = database, syncPreferences = preferences)
            val reopened = database.articleDao().getArticle(articleId)
            assertEquals(.42f, reopened?.readProgress ?: 0f, .001f)
            assertEquals(openedAt, reopened?.lastOpenedAt)
            repository.delete(articleId)
            articleId = null
        } finally {
            articleId?.let { runCatching { repository.delete(it) } }
            repository.disconnectSync(account)
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun remoteFieldsMergeIndependentlyAndTombstoneBlocksLaterProgress() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val account = "test-${UUID.randomUUID()}"
        val repository = ArticleRepository(context, database.articleDao(), emptyList(), database = database, syncPreferences = testPreferences(context))
        var articleId: String? = null
        try {
            articleId = repository.captureSharedContent("Local markdown")
            database.articleDao().upsertResult(
                ProcessingResultEntity(
                    articleId = articleId,
                    processorId = ProcessorId.KLEAD.storedValue,
                    processorVersion = "local-1",
                    markdown = "Local processor result",
                    title = null,
                    author = null,
                    excerpt = null,
                    warnings = "",
                    lastError = null,
                    updatedAt = 1L,
                ),
            )
            repository.beginSync(account)
            repository.applyRemoteSync(account, listOf(
                com.felipeserver.nous_readitlater.data.SyncChange(articleId, "remote-title", 100,
                    mapOf("title" to "Remote title")),
                com.felipeserver.nous_readitlater.data.SyncChange(articleId, "remote-progress", 101,
                    mapOf("readProgress" to "0.63", "lastOpenedAt" to "1800000000000")),
                com.felipeserver.nous_readitlater.data.SyncChange(articleId, "stale-title", 99,
                    mapOf("title" to "Stale title")),
            ))
            val merged = database.articleDao().getArticle(articleId)
            assertEquals("Remote title", merged?.title)
            assertEquals("Local markdown", merged?.primaryMarkdown)
            assertEquals(.63f, merged?.readProgress ?: 0f, .001f)
            assertEquals(
                "Local processor result",
                database.articleDao().getResult(articleId, ProcessorId.KLEAD.storedValue)?.markdown,
            )

            repository.applyRemoteSync(account, listOf(
                com.felipeserver.nous_readitlater.data.SyncChange(articleId, "delete", 200, mapOf("deleted" to "true")),
                com.felipeserver.nous_readitlater.data.SyncChange(articleId, "late-progress", 1000, mapOf("readProgress" to "0.9")),
            ))
            assertEquals(null, database.articleDao().getArticle(articleId))
        } finally {
            articleId?.let { repository.delete(it) }
            repository.disconnectSync(account)
            database.close()
        }
    }

    @Test
    fun restoredArticleKeepsItsOriginalSavedDateWhenMetadataArrivesFirst() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val account = "test-${UUID.randomUUID()}"
        val repository = ArticleRepository(context, database.articleDao(), emptyList(), database = database, syncPreferences = testPreferences(context))
        val articleId = UUID.randomUUID().toString()
        val savedAt = 1_660_000_000_123L
        try {
            repository.beginSync(account)
            repository.applyRemoteSync(account, listOf(
                com.felipeserver.nous_readitlater.data.SyncChange(articleId, "remote-title", 2, mapOf("title" to "Título atualizado")),
            ))
            assertEquals(null, database.articleDao().getArticle(articleId))
            assertTrue(repository.needsSyncContent(account, articleId, 1, "remote-save"))
            repository.applyRemoteSync(account, listOf(
                com.felipeserver.nous_readitlater.data.SyncChange(articleId, "remote-save", 1, mapOf(
                    "createdAt" to savedAt.toString(), "title" to "Título original", "primaryMarkdown" to "Texto salvo",
                )),
            ))
            assertFalse(repository.needsSyncContent(account, articleId, 1, "remote-save"))
            repository.applyRemoteSync(account, listOf(
                com.felipeserver.nous_readitlater.data.SyncChange(articleId, "remote-progress", 3, mapOf("readProgress" to "0.4")),
            ))
            val article = database.articleDao().getArticle(articleId)
            assertEquals(savedAt, article?.createdAt)
            assertEquals("Título atualizado", article?.title)
        } finally {
            repository.disconnectSync(account)
            database.close()
        }
    }

    @Test
    fun duplicateLinkPreservesExistingArticleAndSingleSyncOperation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val account = "capture-${UUID.randomUUID()}"
        var fetches = 0
        val repository = ArticleRepository(context, database.articleDao(),
            listOf(RecordingProcessor(ProcessorId.KLEAD, mutableListOf())),
            fetcher = object : HtmlFetcher {
                override suspend fun fetch(url: String): FetchedHtml {
                    fetches++
                    return FetchedHtml("<article>Saved</article>", url)
                }
            }, database = database, syncPreferences = testPreferences(context))
        try {
            repository.beginSync(account)
            val id = repository.captureSharedContent("https://example.com/duplicate")
            assertEquals(1, repository.readPendingSync(account).size)
            repository.archive(id)
            assertEquals(id, repository.captureSharedContent("https://example.com/duplicate"))
            assertEquals(1, fetches)
            assertEquals(1, database.articleDao().allArticles().size)
            assertNotNull(database.articleDao().getArticle(id)?.archivedAt)
            repository.delete(id)
        } finally {
            repository.disconnectSync(account)
            database.close()
        }
    }

    @Test
    fun starterArticlesRetryFailedSourcesAndDoNotResurrectDeletedSamples() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val seedPrefs = context.getSharedPreferences("starter-test-${UUID.randomUUID()}", Context.MODE_PRIVATE)
        val accountPrefs = testPreferences(context)
        val first = "https://example.com/starter"
        val redirected = "https://example.com/redirected"
        val second = "https://example.com/retry"
        val attempts = mutableMapOf<String, Int>()
        fun repository() = ArticleRepository(context, database.articleDao(),
            listOf(RecordingProcessor(ProcessorId.KLEAD, mutableListOf())),
            fetcher = object : HtmlFetcher {
                override suspend fun fetch(url: String): FetchedHtml {
                    val count = (attempts[url] ?: 0) + 1
                    attempts[url] = count
                    if (url == second && count == 1) throw java.io.IOException("Temporary failure")
                    return FetchedHtml("<article>Readable sample</article>", if (url == first) redirected else url)
                }
            }, database = database, syncPreferences = accountPrefs, starterPreferences = seedPrefs)
        val repo = repository()
        try {
            repo.seedArticles(listOf(first, second, first))
            assertEquals(1, database.articleDao().allArticles().size)
            val existing = database.articleDao().allArticles().single()
            assertEquals(redirected, existing.url)
            repo.delete(existing.id)
            repository().seedArticles(listOf(first, second))
            assertEquals(1, attempts[first])
            assertEquals(2, attempts[second])
            assertEquals(listOf(second), database.articleDao().allArticles().map { it.url })
            repository().seedArticles(listOf(first, second))
            assertEquals(2, attempts[second])
        } finally {
            database.articleDao().allArticles().forEach { repo.delete(it.id) }
            seedPrefs.edit().clear().commit()
            database.close()
        }
    }

    @Test
    fun allProcessorsFailWithoutCommittingEmptyArticleOrOutbox() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val account = "capture-${UUID.randomUUID()}"
        val processor = RecordingProcessor(ProcessorId.KLEAD, mutableListOf()).apply { shouldFail = true }
        val repository = ArticleRepository(context, database.articleDao(), listOf(processor),
            fetcher = object : HtmlFetcher {
                override suspend fun fetch(url: String) = FetchedHtml("<html></html>", url)
            }, database = database, syncPreferences = testPreferences(context))
        try {
            repository.beginSync(account)
            assertTrue(runCatching { repository.captureSharedContent("https://example.com/empty") }.isFailure)
            assertTrue(database.articleDao().allArticles().isEmpty())
            assertTrue(repository.readPendingSync(account).isEmpty())
        } finally {
            repository.disconnectSync(account)
            database.close()
        }
    }

    @Test
    fun fallbackProcessorSucceedsAndFailureIsPreserved() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val failed = RecordingProcessor(ProcessorId.KLEAD, mutableListOf()).apply { shouldFail = true }
        val fallback = RecordingProcessor(ProcessorId.READABILITY_XBERG, mutableListOf())
        val repository = ArticleRepository(context, database.articleDao(), listOf(failed, fallback),
            fetcher = object : HtmlFetcher {
                override suspend fun fetch(url: String) = FetchedHtml("<article>Readable</article>", url)
            }, database = database, syncPreferences = testPreferences(context))
        try {
            val id = repository.captureSharedContent("https://example.com/fallback")
            assertEquals(fallback.id.storedValue, database.articleDao().getArticle(id)?.primaryProcessor)
            assertNotNull(database.articleDao().getResult(id, failed.id.storedValue)?.lastError)
            repository.delete(id)
        } finally {
            database.close()
        }
    }

    private class RecordingProcessor(
        override val id: ProcessorId,
        private val receivedHtml: MutableList<String>,
    ) : ArticleProcessor {
        override val version = "test-1"
        var shouldFail = false

        override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
            receivedHtml += html
            if (shouldFail) throw IllegalStateException("expected failure")
            return ProcessingOutput(markdown = "# ${id.displayName}\n\nSnapshot body")
        }
    }

    private fun testPreferences(context: Context) =
        context.getSharedPreferences("article-repository-test-${UUID.randomUUID()}", Context.MODE_PRIVATE)
}
