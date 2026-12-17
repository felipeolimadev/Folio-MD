package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.data.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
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

    @Test fun processorResolvesRelativeImagesAgainstSavedArticleUrl() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val markdown = """
                <picture>
                  <source srcset="../media/image.png?width=640&amp;format=webp 1x, ../media/image@2x.png 2x">
                </picture>
                <img src="/placeholder.gif" data-src="../media/lazy.png" alt="Lazy">
                <video poster="../media/poster.png" src="https://example.com/movie.mp4"></video>
            """.trimIndent()
            db.articleDao().upsertArticle(article("relative").copy(primaryMarkdown = markdown))
            db.offlineMediaDao().insert(OfflineMediaJob("relative"))
            val calls = mutableListOf<String>()
            val processor = OfflineMediaProcessor(db, OfflineImageCapture(SyncMediaStore(context)) { url, _ ->
                calls += url
                null
            })

            assertTrue(processor.run("relative", 0))
            assertEquals(
                listOf(
                    "https://example.com/media/image.png?width=640&format=webp",
                    "https://example.com/media/image@2x.png",
                    "https://example.com/media/lazy.png",
                    "https://example.com/media/poster.png",
                ),
                calls,
            )
            assertEquals(4, db.offlineMediaDao().get("relative")?.eligible)
            assertEquals(0, db.offlineMediaDao().get("relative")?.present)
        } finally { db.close() }
    }

    @Test fun processorResolvesBlockquoteMultilineReferenceDefinitions() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val markdown = """
                > ![Hero][hero]
                >
                > [hero]:
                >   <../media/hero.png>
                >   "Hero title"
            """.trimIndent()
            db.articleDao().upsertArticle(article("blockquote").copy(primaryMarkdown = markdown))
            db.offlineMediaDao().insert(OfflineMediaJob("blockquote"))
            val calls = mutableListOf<String>()
            val processor = OfflineMediaProcessor(db, OfflineImageCapture(SyncMediaStore(context)) { url, _ ->
                calls += url
                null
            })

            assertTrue(processor.run("blockquote", 0))
            assertEquals(listOf("https://example.com/media/hero.png"), calls)
            assertEquals(1, db.offlineMediaDao().get("blockquote")?.eligible)
            assertEquals(0, db.offlineMediaDao().get("blockquote")?.present)
        } finally { db.close() }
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

    @Test fun explicitRetryReopensOnlyPartialAndPreservesCounts() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        try {
            val dao = db.offlineMediaDao()
            db.articleDao().upsertArticle(article("a"))
            dao.insert(OfflineMediaJob("a", "partial", 8, 3))
            assertEquals(1, dao.observePartialCount().first())
            assertEquals(listOf(OfflineMediaSummary("a", "Title", 8, 3)), dao.observePartial(5, 0).first())
            assertEquals(1, dao.reopenPartial("a"))
            assertEquals(0, dao.observePartialCount().first())
            assertEquals(1, dao.observePendingCount().first())
            assertTrue(dao.observePartial(5, 0).first().isEmpty())
            assertEquals(OfflineMediaJob("a", "pending", 8, 3), dao.get("a"))
            assertEquals(0, dao.reopenPartial("a"))
            assertEquals(listOf("a"), dao.pending("", 10))
            dao.finish("a", "eligible_done", 8, 8)
            assertEquals(0, dao.reopenPartial("a"))
            db.articleDao().deleteArticle("a")
            assertEquals(0, dao.reopenPartial("a"))
        } finally { db.close() }
    }

}
