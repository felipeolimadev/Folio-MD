package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OfflineMediaWorkTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun article(id: String) = ArticleEntity(id, "https://example.com/a", "Title",
        null, null, "link", null, "![x](https://example.com/a.png)", null, 0L)

    @Test fun pendingJournalSurvivesReopenAndPartialDoesNotRetryForever() = runBlocking {
        val name = "media-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            db.articleDao().upsertArticle(article("a"))
            db.offlineMediaDao().insert(OfflineMediaJob("a"))
            db.close()
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
            assertEquals(listOf("a"), db.offlineMediaDao().pending("", 10))
            var calls = 0
            val processor = OfflineMediaProcessor(db, OfflineImageCapture(SyncMediaStore(context)) { _, _ -> calls++; null })
            assertTrue(processor.run("a", 0))
            assertEquals("pending", db.offlineMediaDao().get("a")?.status)
            assertEquals(1, db.offlineMediaDao().get("a")?.eligible)
            assertEquals(0, db.offlineMediaDao().get("a")?.present)
            assertTrue(processor.run("a", 1))
            assertFalse(processor.run("a", 2))
            assertEquals("partial", db.offlineMediaDao().get("a")?.status)
            assertFalse(processor.run("a", 3))
            assertEquals(3, calls)
            assertNotNull(db.articleDao().getArticle("a"))
            db.articleDao().deleteArticle("a")
            assertNull(db.offlineMediaDao().get("a"))
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun exhaustedAttemptBudgetPreservesLastCountsWithoutNetwork() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            db.articleDao().upsertArticle(article("a"))
            db.offlineMediaDao().insert(OfflineMediaJob("a", eligible = 8, present = 3))
            var calls = 0
            val processor = OfflineMediaProcessor(db, OfflineImageCapture(SyncMediaStore(context)) { _, _ -> calls++; null })
            assertFalse(processor.run("a", OFFLINE_MEDIA_MAX_ROUNDS))
            assertEquals(0, calls)
            assertEquals(OfflineMediaJob("a", "partial", 8, 3), db.offlineMediaDao().get("a"))
        } finally { db.close() }
    }

}
