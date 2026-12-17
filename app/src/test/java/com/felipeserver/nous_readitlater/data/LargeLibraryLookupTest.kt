package com.felipeserver.nous_readitlater.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class LargeLibraryLookupTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun article(i: Int) = ArticleEntity(
        id = "article-$i", url = "https://example.com/article/$i?q=Keep#Section",
        title = "Article $i", author = null, excerpt = null, sourceKind = "link",
        snapshotFile = "snapshot-$i.html.gz", primaryMarkdown = "Readable article $i",
        primaryProcessor = "klead", createdAt = i.toLong(), readProgress = .25f,
    )

    @Test fun migrationAndIndexedLookupsPreserveLargeLibraryAndHistoricalDuplicates() = runBlocking(Dispatchers.IO) {
        val name = "large-library-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val target = article(4999)
            val duplicate = target.copy(id = "historical-duplicate", createdAt = 6000L)
            val note = ReaderAnnotationEntity(target.id, "note", "Readable", "Keep note", 0, 42L)
            db.withTransaction {
                for (i in 0 until 5000) db.articleDao().upsertArticle(article(i))
                db.articleDao().upsertArticle(duplicate)
                db.annotationDao().put(note)
            }
            db.close()
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sqlite ->
                sqlite.execSQL("DROP INDEX index_articles_sourceKind_url_createdAt")
                sqlite.execSQL("DROP INDEX index_articles_snapshotFile")
                sqlite.stripPostV11ArticleColumns()
                sqlite.version = 10
            }
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_10_11, ArticleDatabase.MIGRATION_11_12, ArticleDatabase.MIGRATION_12_13, ArticleDatabase.MIGRATION_13_14, ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16).build()
            val dao = db.articleDao()
            assertEquals(5001, dao.mediaArticleIds().size)
            assertEquals(target, dao.getArticle(target.id))
            assertEquals(duplicate, dao.getArticle(duplicate.id))
            assertEquals(note, db.annotationDao().get(target.id, note.id))
            assertEquals(duplicate.id, dao.findExactCapturedLinkId(target.url!!))
            val identity = CaptureUrlIdentity.fromValidated("https://EXAMPLE.com:443/article/4999?q=Keep#Section")
            assertEquals(duplicate.id, dao.findEquivalentCapturedLinkId(identity.origin, identity.alternateOrigin, identity.suffix))
            assertNull(dao.findEquivalentCapturedLinkId(identity.origin, identity.alternateOrigin, "/article/4999?q=keep#Section"))
            assertTrue(dao.hasSnapshot(target.snapshotFile!!))
            assertFalse(dao.hasSnapshot("absent.html.gz"))
            assertEquals(setOf(target.snapshotFile, article(0).snapshotFile),
                dao.referencedSnapshotNames(listOf(target.snapshotFile!!, article(0).snapshotFile!!, "absent.html.gz")).toSet())
            assertNull(dao.findEquivalentCapturedLinkId(identity.origin, identity.alternateOrigin, "/Article/4999?q=Keep#Section"))
            assertNull(dao.findEquivalentCapturedLinkId(identity.origin, identity.alternateOrigin, "/article/4999?q=Keep#section"))
            val sqlite = db.openHelper.writableDatabase
            fun plan(sql: String, arg: String): String = sqlite.query("EXPLAIN QUERY PLAN " + sql, arrayOf(arg)).use { c ->
                buildString { while (c.moveToNext()) append(c.getString(3)).append(' ') }
            }
            assertTrue(plan("SELECT id FROM articles WHERE sourceKind = 'link' AND url = ? AND length(trim(primaryMarkdown)) > 0 ORDER BY createdAt DESC LIMIT 1", target.url!!).contains("index_articles_sourceKind_url_createdAt"))
            assertTrue(plan("SELECT EXISTS(SELECT 1 FROM articles WHERE snapshotFile = ?)", target.snapshotFile!!).contains("index_articles_snapshotFile"))
            dao.deleteArticle(duplicate.id)
            assertEquals(target.id, dao.findExactCapturedLinkId(target.url!!))
            assertTrue(dao.hasSnapshot(target.snapshotFile!!))
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
