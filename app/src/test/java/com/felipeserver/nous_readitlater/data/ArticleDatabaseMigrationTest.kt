package com.felipeserver.nous_readitlater.data

import android.app.Application
import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ArticleDatabaseMigrationTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun migration13To14AddsManyToManyCatalogTablesWithoutLosingArticles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = temporary.newFile("legacy-v13.db")
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(13) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE articles (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE sync_field_state (accountId TEXT NOT NULL, articleId TEXT NOT NULL, field TEXT NOT NULL, revision INTEGER NOT NULL, operationId TEXT NOT NULL, valueJson TEXT NOT NULL, PRIMARY KEY(accountId, articleId, field))")
                        db.execSQL("INSERT INTO articles (id, title) VALUES ('article-1', 'Preserved')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )

        try {
            val db = helper.writableDatabase
            db.execSQL("PRAGMA foreign_keys = ON")
            ArticleDatabase.MIGRATION_13_14.migrate(db)
            val indexes = db.query("PRAGMA index_list('sync_field_state')").use { cursor ->
                val names = mutableSetOf<String>()
                val nameIndex = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) names += cursor.getString(nameIndex)
                names
            }
            assertTrue("index_sync_field_state_accountId_field_articleId" in indexes)
            db.query("SELECT title FROM articles WHERE id = 'article-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Preserved", cursor.getString(0))
            }
            db.execSQL("INSERT INTO folio_collections (id, name, normalizedName, createdAt) VALUES ('c1', 'Research', 'research', 1)")
            db.execSQL("INSERT INTO folio_tags (id, name, normalizedName, createdAt) VALUES ('t1', 'Read later', 'read later', 1)")
            db.execSQL("INSERT INTO article_collections (articleId, collectionId) VALUES ('article-1', 'c1')")
            db.execSQL("INSERT INTO article_tags (articleId, tagId) VALUES ('article-1', 't1')")
            db.execSQL("DELETE FROM articles WHERE id = 'article-1'")
            db.query("SELECT COUNT(*) FROM article_collections").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM article_tags").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM folio_collections").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
        } finally {
            helper.close()
        }
    }

    @Test fun migration14To15BackfillsSearchDocumentsAndMaintainsTriggers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = temporary.newFile("legacy-v14.db")
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(14) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE articles (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, author TEXT, excerpt TEXT, primaryMarkdown TEXT NOT NULL, createdAt INTEGER NOT NULL, archivedAt INTEGER)")
                        db.execSQL("CREATE TABLE reader_annotations (articleId TEXT NOT NULL, id TEXT NOT NULL, quote TEXT NOT NULL, note TEXT NOT NULL, block INTEGER, createdAt INTEGER NOT NULL, deleted INTEGER NOT NULL, PRIMARY KEY(articleId, id))")
                        db.execSQL("INSERT INTO articles (id, title, author, excerpt, primaryMarkdown, createdAt) VALUES ('article-1', 'Legacy title', 'Author', 'Legacy excerpt', 'A preserved orchid paragraph.', 10)")
                        db.execSQL("INSERT INTO reader_annotations (articleId, id, quote, note, block, createdAt, deleted) VALUES ('article-1', 'note-1', 'Orchid quotation', 'Legacy note', 1, 11, 0)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )

        try {
            val db = helper.writableDatabase
            ArticleDatabase.MIGRATION_14_15.migrate(db)

            fun matches(term: String): Int = db.query(
                "SELECT COUNT(*) FROM library_search_fts WHERE library_search_fts MATCH '$term'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                cursor.getInt(0)
            }
            assertEquals(1, matches("preserved"))
            assertEquals(1, matches("quotation"))

            db.execSQL("UPDATE articles SET primaryMarkdown = 'A refreshed amber paragraph.' WHERE id = 'article-1'")
            assertEquals(1, matches("orchid"))
            assertEquals(1, matches("amber"))

            db.execSQL("UPDATE reader_annotations SET deleted = 1, quote = '', note = '' WHERE articleId = 'article-1' AND id = 'note-1'")
            assertEquals(0, matches("quotation"))
            assertEquals(0, matches("orchid"))

            db.execSQL("DELETE FROM articles WHERE id = 'article-1'")
            db.query("SELECT COUNT(*) FROM library_search_meta").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
        } finally {
            helper.close()
        }
    }

    @Test fun migration15To16AddsHighlightColorDefaultAndPreservesExistingAnnotations() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = temporary.newFile("legacy-v15.db")
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(15) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE reader_annotations (articleId TEXT NOT NULL, id TEXT NOT NULL, quote TEXT NOT NULL, note TEXT NOT NULL, block INTEGER, createdAt INTEGER NOT NULL, deleted INTEGER NOT NULL, PRIMARY KEY(articleId, id))")
                        db.execSQL("INSERT INTO reader_annotations (articleId, id, quote, note, block, createdAt, deleted) VALUES ('article-1', 'highlight-1', 'Kept quote', 'Kept comment', 4, 123, 0)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )

        try {
            val db = helper.writableDatabase
            ArticleDatabase.MIGRATION_15_16.migrate(db)

            db.query("SELECT quote, note, block, createdAt, deleted, highlightColor FROM reader_annotations WHERE articleId = 'article-1' AND id = 'highlight-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Kept quote", cursor.getString(0))
                assertEquals("Kept comment", cursor.getString(1))
                assertEquals(4, cursor.getInt(2))
                assertEquals(123L, cursor.getLong(3))
                assertEquals(0, cursor.getInt(4))
                assertEquals(ReaderHighlightColor.DEFAULT, cursor.getString(5))
            }
        } finally {
            helper.close()
        }
    }

    @Test fun migration12To13AddsFavoriteDefaultWithoutLosingExistingArticle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = temporary.newFile("legacy-v12.db")
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE articles (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE sync_field_state (accountId TEXT NOT NULL, articleId TEXT NOT NULL, field TEXT NOT NULL, revision INTEGER NOT NULL, operationId TEXT NOT NULL, valueJson TEXT NOT NULL, PRIMARY KEY(accountId, articleId, field))")
                        db.execSQL("INSERT INTO articles (id, title) VALUES ('article-1', 'Preserved')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )

        try {
            val db = helper.writableDatabase
            ArticleDatabase.MIGRATION_12_13.migrate(db)

            db.query("SELECT title, isFavorite FROM articles WHERE id = 'article-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Preserved", cursor.getString(0))
                assertEquals(0, cursor.getInt(1))
            }

            db.execSQL("UPDATE articles SET isFavorite = 1 WHERE id = 'article-1'")
            db.query("SELECT isFavorite FROM articles WHERE id = 'article-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
        } finally {
            helper.close()
        }
    }
}
