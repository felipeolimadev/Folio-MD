package com.felipeserver.nous_readitlater.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.processing.ArticleProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CaptureQueueTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun repository(db: ArticleDatabase, fetcher: HtmlFetcher = object : HtmlFetcher {
        override suspend fun fetch(url: String): FetchedHtml = throw IOException("offline")
    }, processors: List<ArticleProcessor> = emptyList()) = ArticleRepository(
        context, db.articleDao(), processors, fetcher, db,
        syncPreferences = context.getSharedPreferences("queue-test-${UUID.randomUUID()}", Context.MODE_PRIVATE),
    )

    @Test fun pendingSurvivesReopenAndSameOperationCannotDuplicateText() = runBlocking {
        val name = "queue-test-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val id = CaptureQueue(db.captureQueueDao()).enqueue("Text to keep")
            assertEquals(listOf(id), db.captureQueueDao().recoverableIds(10))
            assertTrue(db.articleDao().allArticles().isEmpty())
            db.close()
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
            // Simulate process death after the worker claimed an item.
            assertEquals(1, db.captureQueueDao().begin(id, "abandoned"))
            val result = repository(db).captureQueued(id)!!
            assertEquals("saved", result.status)
            assertNull(result.payload)
            assertEquals("Text to keep", db.articleDao().getArticle(result.articleId!!)?.primaryMarkdown)
            assertEquals(result.articleId, repository(db).captureQueued(id)?.articleId)
            // Retrying enqueue with the same operation ID must not resurrect it.
            CaptureQueue(db.captureQueueDao()).enqueue("Text to keep", id)
            assertEquals(1, db.articleDao().allArticles().size)
            assertTrue(db.captureQueueDao().recoverableIds(10).isEmpty())
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun failureCanBeRetriedAndCancelledWithoutFalseSuccess() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val id = CaptureQueue(dao).enqueue("https://example.com/offline")
            val result = repository(db).captureQueued(id)!!
            assertEquals("failed", result.status)
            assertNotNull(result.payload)
            assertNull(result.articleId)
            assertEquals(1, dao.retry(id))
            assertEquals(0, dao.retry(id))
            assertEquals(1, dao.cancel(id))
            assertEquals("cancelled", repository(db).captureQueued(id)?.status)
            assertNull(dao.get(id)?.payload)
            assertTrue(db.articleDao().allArticles().isEmpty())
        } finally { db.close() }
    }

    @Test fun staleLeaseCannotCommitOrChangeNewAttempt() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val id = CaptureQueue(dao).enqueue("queued")
            assertEquals(1, dao.begin(id, "old"))
            assertEquals(1, dao.begin(id, "new"))
            assertEquals(0, dao.complete(id, "old", "bad"))
            assertEquals(0, dao.fail(id, "old"))
            assertEquals(0, dao.interrupt(id, "old"))
            assertEquals("running", dao.get(id)?.status)
            assertEquals(1, dao.cancel(id))
            assertEquals(0, dao.complete(id, "new", "bad"))
        } finally { db.close() }
    }

    @Test fun duplicateLinksResolveToExistingArticleWithoutRefetch() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val queue = CaptureQueue(dao)
            var fetches = 0
            val repo = repository(db, object : HtmlFetcher {
                override suspend fun fetch(url: String): FetchedHtml {
                    fetches++
                    return FetchedHtml("<article>Readable</article>", url)
                }
            }, listOf(object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String) = ProcessingOutput("Readable")
            }))
            val one = repo.captureQueued(queue.enqueue("https://example.com/article"))!!
            val two = repo.captureQueued(queue.enqueue("https://example.com/article"))!!
            assertEquals("saved", one.status)
            assertEquals("saved", two.status)
            assertEquals(one.articleId, two.articleId)
            assertEquals(1, fetches)
            assertEquals(1, db.articleDao().allArticles().size)
        } finally { db.close() }
    }

    @Test fun cancelledLeaseRollsBackArticleAndProcessingResults() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val item = CaptureQueue(dao).enqueue("https://example.com/cancel")
            val repo = repository(db, object : HtmlFetcher {
                override suspend fun fetch(url: String) = FetchedHtml("<article>Readable</article>", url)
            }, listOf(object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
                    assertEquals(1, dao.cancel(item))
                    return ProcessingOutput("Readable")
                }
            }))
            val result = repo.captureQueued(item)!!
            assertEquals("cancelled", result.status)
            assertNull(result.articleId)
            assertTrue(db.articleDao().allArticles().isEmpty())
        } finally { db.close() }
    }

    @Test fun migrationAddsQueueWithoutChangingExistingArticle() = runBlocking(Dispatchers.IO) {
        val name = "queue-migration-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val id = repository(db).captureSharedContent("Existing article")
            // Reconstruct the v5 schema from the unchanged tables of v6.
            // This exercises the real Room migration; not a historical APK backup.
            db.close()
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sqlite ->
                sqlite.execSQL("DROP TABLE offline_media_jobs")
                sqlite.execSQL("DROP TABLE capture_queue")
                sqlite.version = 5
            }
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_5_6, ArticleDatabase.MIGRATION_6_7).build()
            assertEquals("Existing article", db.articleDao().getArticle(id)?.primaryMarkdown)
            val item = CaptureQueue(db.captureQueueDao()).enqueue("New capture")
            assertEquals("pending", db.captureQueueDao().get(item)?.status)
            assertEquals(1, db.articleDao().allArticles().size)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun outstandingProjectionPrioritizesFailuresAndExcludesTerminalRows() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val queue = CaptureQueue(dao)
            val pending = queue.enqueue("x".repeat(300))
            val failed = queue.enqueue("Failed capture")
            val cancelled = queue.enqueue("Discard")
            dao.begin(failed, "attempt")
            dao.fail(failed, "attempt")
            dao.cancel(cancelled)
            assertEquals(2, dao.observeOutstandingCount().first())
            assertEquals(failed, dao.observeOutstanding(1, 0).first().single().id)
            val second = dao.observeOutstanding(1, 1).first().single()
            assertEquals(pending, second.id)
            assertEquals(160, second.preview.length)
        } finally { db.close() }
    }

    @Test fun stagesBelongToCurrentLeaseAndRemainRecoverable() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val id = CaptureQueue(dao).enqueue("https://example.com/stages")
            dao.begin(id, "old")
            assertEquals(1, dao.advance(id, "old", "downloading"))
            assertEquals(listOf(id), dao.recoverableIdsAfter("", 10))
            assertEquals("downloading", dao.observeOutstanding(5, 0).first().single().status)
            assertEquals(1, dao.begin(id, "new"))
            assertEquals(0, dao.advance(id, "old", "extracting"))
            assertEquals(0, dao.advance(id, "new", "saved"))
            assertEquals(1, dao.advance(id, "new", "extracting"))
            assertEquals(1, dao.advance(id, "new", "persisting"))
            assertEquals(1, dao.cancel(id))
            assertEquals(0, dao.advance(id, "new", "persisting"))
            assertEquals(0, dao.complete(id, "new", "article"))
        } finally { db.close() }
    }

    @Test fun repositoryReportsActualDownloadAndExtractionBeforeCommit() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val operation = CaptureQueue(dao).enqueue("https://example.com/actual")
            val repo = repository(db, object : HtmlFetcher {
                override suspend fun fetch(url: String): FetchedHtml {
                    assertEquals("downloading", dao.get(operation)?.status)
                    return FetchedHtml("<article>Readable</article>", url)
                }
            }, listOf(object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
                    assertEquals("extracting", dao.get(operation)?.status)
                    return ProcessingOutput("Readable")
                }
            }))
            val result = repo.captureQueued(operation)!!
            assertEquals("saved", result.status)
            assertNotNull(db.articleDao().getArticle(result.articleId!!))
        } finally { db.close() }
    }

    @Test fun batchValidatesEveryLinkBeforeInsertAndReusesStableIds() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val queue = CaptureQueue(dao)
            val batchId = UUID.randomUUID().toString()
            val invalid = "https://example.com/ok\ninvalid"
            assertTrue(runCatching { queue.enqueueBatch(invalid, batchId) }.exceptionOrNull() is IllegalArgumentException)
            assertTrue(dao.recoverableIds(20).isEmpty())
            val raw = "https://example.com/one\nhttps://example.com/a/../one\n\nhttps://example.com/two"
            val ids = queue.enqueueBatch(raw, batchId)
            assertEquals(2, ids.size)
            assertEquals(ids.toSet(), dao.recoverableIds(20).toSet())
            assertEquals("https://example.com/one", dao.get(ids[0])?.payload)
            dao.cancel(ids[0])
            assertEquals(ids, queue.enqueueBatch(raw, batchId))
            assertEquals("cancelled", dao.get(ids[0])?.status)
            assertEquals(listOf(ids[1]), dao.recoverableIds(20))
            val newIds = queue.enqueueBatch(raw, UUID.randomUUID().toString())
            assertTrue(newIds.none { it in ids })
        } finally { db.close() }
    }

    @Test fun invalidAndOversizedPayloadsDoNotCreateRows() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val queue = CaptureQueue(db.captureQueueDao())
            for (input in listOf("   ", "é".repeat(300_000))) {
                assertTrue(runCatching { queue.enqueue(input) }.exceptionOrNull() is IllegalArgumentException)
            }
            assertTrue(db.captureQueueDao().recoverableIds(10).isEmpty())
        } finally { db.close() }
    }
}
