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
            processor.run("a")
            assertEquals("partial", db.offlineMediaDao().get("a")?.status)
            assertEquals(1, db.offlineMediaDao().get("a")?.eligible)
            processor.run("a")
            assertEquals(1, calls)
            db.articleDao().deleteArticle("a")
            assertNull(db.offlineMediaDao().get("a"))
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
