package com.felipeserver.nous_readitlater.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.ProtocolException
import javax.net.ssl.SSLException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CaptureQueueWorkerTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun repairPagesAllRecoverableItemsAndOnlyLinksNeedNetwork() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val queue = CaptureQueue(dao)
            val link = queue.enqueue("https://example.com/one")
            val text = queue.enqueue("Plain text")
            val selected = queue.enqueue("Selection with https://example.com/embedded", selectedText = true)
            val running = queue.enqueue("https://example.com/two")
            val cancelled = queue.enqueue("Discard")
            val failed = queue.enqueue("Failed")
            dao.begin(running, "previous-process")
            dao.advance(running, "previous-process", "extracting")
            dao.cancel(cancelled)
            dao.begin(failed, "failed-attempt")
            dao.fail(failed, "failed-attempt")
            val scheduled = mutableListOf<Pair<String, Boolean>>()
            val dispatcher = CaptureQueueDispatcher(dao) { id, network -> scheduled += id to network }
            dispatcher.repair(pageSize = 1)
            assertEquals(mapOf(link to true, text to false, running to true, selected to false), scheduled.toMap())
            assertEquals(4, scheduled.size)
            assertFalse(CaptureQueueScheduler.workName(link) == CaptureQueueScheduler.workName(text))
            assertEquals("folio:capture:item:$link", CaptureQueueScheduler.workName(link))
            assertEquals("extracting", dao.get(running)?.status)
        } finally { db.close() }
    }

    @Test fun repairCanRecoverAfterSchedulerFailureWithoutDiscardingJournal() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val id = CaptureQueue(dao).enqueue("https://example.com/repair")
            val broken = CaptureQueueDispatcher(dao) { _, _ -> throw IOException("scheduler unavailable") }
            assertTrue(runCatching { broken.repair() }.exceptionOrNull() is IOException)
            assertEquals("pending", dao.get(id)?.status)
            val repaired = mutableListOf<String>()
            CaptureQueueDispatcher(dao) { key, _ -> repaired += key }.repair()
            assertEquals(listOf(id), repaired)
            assertEquals("pending", dao.get(id)?.status)
        } finally { db.close() }
    }

    @Test fun transientFailuresRetryWithinBudgetButNeverIgnoreRetryAfter() {
        assertTrue(CaptureQueueRetry.shouldRetry(IOException("offline"), 1))
        assertTrue(CaptureQueueRetry.shouldRetry(CaptureHttpException(503, "30"), 3))
        assertFalse(CaptureQueueRetry.shouldRetry(CaptureHttpException(429, "31"), 1))
        assertFalse(CaptureQueueRetry.shouldRetry(CaptureHttpException(429, "Wed, 16 Dec 2026 15:00:00 GMT"), 1))
        assertFalse(CaptureQueueRetry.shouldRetry(CaptureHttpException(404), 1))
        assertFalse(CaptureQueueRetry.shouldRetry(SSLException("certificate"), 1))
        assertFalse(CaptureQueueRetry.shouldRetry(ProtocolException("invalid"), 1))
        assertFalse(CaptureQueueRetry.shouldRetry(IllegalArgumentException("invalid"), 1))
        assertFalse(CaptureQueueRetry.shouldRetry(IOException("offline"), 4))
    }

    @Test fun workerModePersistsRetryBudgetAndManualRetryResetsIt() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.captureQueueDao()
            val id = CaptureQueue(dao).enqueue("https://example.com/offline")
            val repo = ArticleRepository(context, db.articleDao(), emptyList(), object : HtmlFetcher {
                override suspend fun fetch(url: String): FetchedHtml = throw IOException("offline")
            }, db)
            repeat(3) { index ->
                val item = repo.captureQueued(id, retryTransient = true)!!
                assertEquals("pending", item.status)
                assertEquals(index + 1, item.attempts)
                assertNotNull(item.payload)
            }
            val exhausted = repo.captureQueued(id, retryTransient = true)!!
            assertEquals("failed", exhausted.status)
            assertEquals(4, exhausted.attempts)
            assertNull(exhausted.articleId)
            assertEquals(1, dao.retry(id))
            assertEquals(0, dao.get(id)?.attempts)
            assertEquals("pending", repo.captureQueued(id, retryTransient = true)?.status)
            assertTrue(db.articleDao().allArticles().isEmpty())
        } finally { db.close() }
    }
}
