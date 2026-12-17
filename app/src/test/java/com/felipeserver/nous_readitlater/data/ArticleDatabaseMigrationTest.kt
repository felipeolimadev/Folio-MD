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

    @Test fun migration12To13AddsFavoriteDefaultWithoutLosingExistingArticle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = temporary.newFile("legacy-v12.db")
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE articles (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)")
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
