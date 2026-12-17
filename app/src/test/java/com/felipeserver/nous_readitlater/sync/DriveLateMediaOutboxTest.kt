package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import java.io.ByteArrayOutputStream
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DriveLateMediaOutboxTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val reference = "https://example.com/p.png"
    private fun article(id: String) = ArticleEntity(id, "https://example.com/article", "Title",
        null, null, "link", null, "![Photo]($reference)", null, 1L)
    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                it.toByteArray()
            }
        } finally { bitmap.recycle() }
    }

    @Test fun discoveryReplaysWithoutDuplicatesAndIsAccountAndBodyScoped() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val prefs = context.getSharedPreferences("late-media-${UUID.randomUUID()}", Context.MODE_PRIVATE)
        val repo = ArticleRepository(context, db.articleDao(), emptyList(), database = db, syncPreferences = prefs)
        val store = SyncMediaStore(context)
        val id = UUID.randomUUID().toString()
        val account = "account-a"
        try {
            db.articleDao().upsertArticle(article(id))
            db.offlineMediaDao().insert(OfflineMediaJob(id, "eligible_done", 1, 1))
            repo.beginSync(account)
            val change = repo.readPendingSync(account).single()
            val clock = db.syncDao().clock(account)
            val bytes = png()
            store.saveRestored(id, reference, "image/png", bytes)
            // Files alone are sufficient to repair the missing journal after a crash.
            assertEquals(id, repo.discoverLateMediaPage(account, "", limit = 1))
            assertEquals("", repo.discoverLateMediaPage(account, id, limit = 1))
            val entry = db.lateMediaOutboxDao().page(account, "", 10).single()
            assertEquals(change.operationId, entry.bodyOperationId)
            assertEquals(change.revision, entry.bodyRevision)
            assertEquals(DriveV2Codec.hash(bytes), entry.imageHash)
            assertEquals("", repo.discoverLateMediaPage(account, ""))
            assertEquals(listOf(entry), db.lateMediaOutboxDao().page(account, "", 10))
            assertEquals(clock, db.syncDao().clock(account))
            assertEquals(listOf(change), repo.readPendingSync(account))
            assertTrue(db.lateMediaOutboxDao().page("account-b", "", 10).isEmpty())
            assertTrue(runCatching { repo.discoverLateMediaPage("account-b", "") }.exceptionOrNull() is CancellationException)
            // A changed body cannot use the previous revision's journal entry.
            repo.applyRemoteSync(account, listOf(SyncChange(id, "replacement", change.revision + 1,
                mapOf("primaryMarkdown" to "No images"))))
            repo.discoverLateMediaPage(account, "")
            assertTrue(db.lateMediaOutboxDao().page(account, "", 10).isEmpty())
            repo.disconnectSync(account)
            assertTrue(runCatching { repo.discoverLateMediaPage(account, "") }.exceptionOrNull() is CancellationException)
        } finally { db.close() }
    }

    @Test fun supersededSessionCannotApplyRemoteChangesAcknowledgeOrDiscoverMedia() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val prefs = context.getSharedPreferences("stale-session-test", Context.MODE_PRIVATE)
        val repo = ArticleRepository(context, db.articleDao(), emptyList(), database = db, syncPreferences = prefs)
        val id = UUID.randomUUID().toString()
        val account = "account-generation-test"
        try {
            db.articleDao().upsertArticle(article(id))
            db.offlineMediaDao().insert(OfflineMediaJob(id, "eligible_done", 1, 1))
            repo.beginSync(account)
            val pending = repo.readPendingSync(account).single()
            assertTrue(runCatching {
                repo.acknowledgeSync(account, listOf(pending.operationId)) { false }
            }.exceptionOrNull() is CancellationException)
            assertEquals(listOf(pending), repo.readPendingSync(account))

            val remote = SyncChange(id, "remote-stale", pending.revision + 1,
                mapOf("title" to "Must not apply"))
            assertTrue(runCatching {
                repo.applyRemoteSync(account, listOf(remote)) { false }
            }.exceptionOrNull() is CancellationException)
            assertEquals("Title", db.articleDao().getArticle(id)?.title)

            assertTrue(runCatching {
                repo.discoverLateMediaPage(account, "", sessionIsCurrent = { false })
            }.exceptionOrNull() is CancellationException)
            assertTrue(db.lateMediaOutboxDao().page(account, "", 10).isEmpty())
        } finally { db.close() }
    }

    @Test fun v7MigrationPreservesArticleMediaJobAndJournalSurvivesReopen() = runBlocking(Dispatchers.IO) {
        val name = "late-media-${UUID.randomUUID()}.db"
        val id = UUID.randomUUID().toString()
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val article = article(id)
            val job = OfflineMediaJob(id, "partial", 3, 1)
            db.articleDao().upsertArticle(article)
            db.offlineMediaDao().insert(job)
            db.close()
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use {
                it.execSQL("DROP TABLE late_media_outbox")
                it.execSQL("CREATE TABLE capture_queue_old (id TEXT NOT NULL PRIMARY KEY, payload TEXT, status TEXT NOT NULL, createdAt INTEGER NOT NULL, attempts INTEGER NOT NULL, lease TEXT, articleId TEXT)")
                it.execSQL("INSERT INTO capture_queue_old SELECT id, payload, status, createdAt, attempts, lease, articleId FROM capture_queue")
                it.execSQL("DROP TABLE capture_queue")
                it.execSQL("ALTER TABLE capture_queue_old RENAME TO capture_queue")
                it.execSQL("CREATE INDEX index_capture_queue_status_createdAt ON capture_queue(status, createdAt)")
                it.stripPostV11ArticleColumns()
                it.version = 7
            }
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_7_8, ArticleDatabase.MIGRATION_8_9, ArticleDatabase.MIGRATION_9_10, ArticleDatabase.MIGRATION_10_11, ArticleDatabase.MIGRATION_11_12, ArticleDatabase.MIGRATION_12_13, ArticleDatabase.MIGRATION_13_14, ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16).build()
            assertEquals(article, db.articleDao().getArticle(id))
            assertEquals(job, db.offlineMediaDao().get(id))
            val entry = lateMediaEntry("a", id, 1, "op", SyncLocalImage(reference, "image/png", png()))
            assertTrue(db.lateMediaOutboxDao().insert(entry) >= 0)
            assertEquals(-1L, db.lateMediaOutboxDao().insert(entry))
            db.close()
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
            assertEquals(listOf(entry), db.lateMediaOutboxDao().page("a", "", 10))
            db.articleDao().deleteArticle(id)
            assertTrue(db.lateMediaOutboxDao().page("a", "", 10).isEmpty())
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
