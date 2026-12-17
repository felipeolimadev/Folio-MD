package com.felipeserver.nous_readitlater.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LibrarySearchTest {
    private lateinit var database: ArticleDatabase
    private lateinit var search: LibrarySearchRepository

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java)
            .addMigrations(ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16)
            .addCallback(ArticleDatabase.LIBRARY_SEARCH_CALLBACK)
            .build()
        search = LibrarySearchRepository(database)
    }

    @After fun tearDown() {
        database.close()
    }

    @Test fun searchesArticleMarkdownAndTitleWithAccentInsensitiveMatchingAndSnippet() = runBlocking {
        database.articleDao().upsertArticle(article("cafe", "Café guide", "A quiet place for reading."))
        val results = search.search("CAFE")

        assertEquals(1, results.size)
        assertEquals(LibrarySearchKind.ARTICLE, results.single().kind)
        assertEquals("cafe", results.single().articleId)
        assertTrue(results.single().snippet.contains("<b>Café</b>"))
    }

    @Test fun ranksTitleMatchesAboveBodyMatchesAndBoundsReturnedResults() = runBlocking {
        database.articleDao().upsertArticle(article("title", "Quantum field guide", "A general introduction."))
        database.articleDao().upsertArticle(article("body", "Physics notes", "Quantum systems and measurements."))

        val results = search.search("quantum", limit = 1)
        assertEquals(1, results.size)
        assertEquals("title", results.single().articleId)
        assertTrue(results.single().score > 0.0)
    }

    @Test fun indexesNotesAndHighlightsAndRemovesSoftDeletedAnnotations() = runBlocking {
        database.articleDao().upsertArticle(article("annotations", "Physics", "Introduction."))
        database.annotationDao().put(
            ReaderAnnotationEntity("annotations", "note-1", "Quantum mechanics", "Remember spin states", 2, 10),
        )
        database.annotationDao().put(
            ReaderAnnotationEntity("annotations", "highlight-1", "Quantum entanglement", "", 3, 11),
        )
        database.annotationDao().put(
            ReaderAnnotationEntity("annotations", "blank-1", "", "", null, 12),
        )

        val initial = search.search("quantum")
        assertEquals(setOf(LibrarySearchKind.NOTE, LibrarySearchKind.HIGHLIGHT), initial.map { it.kind }.toSet())
        assertTrue(initial.all { it.articleId == "annotations" && it.articleTitle == "Physics" })
        val noteBody = database.openHelper.readableDatabase.query(
            "SELECT f.body FROM library_search_fts f JOIN library_search_meta m ON m.rowid = f.rowid WHERE m.annotationId = 'note-1'",
        ).use { cursor -> assertTrue(cursor.moveToFirst()); cursor.getString(0) }
        assertTrue("Annotation note text was not indexed: $noteBody", noteBody.contains("spin"))
        val compiledAndQuery = requireNotNull(LibrarySearchQuery.compile("quantum spin"))
        val readableDb = database.openHelper.readableDatabase
        fun matchCount(expression: String): Int = readableDb.query(
            SimpleSQLiteQuery(
                "SELECT COUNT(*) FROM library_search_fts WHERE library_search_fts MATCH ?",
                arrayOf(expression),
            ),
        ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        val rawMatchCount = matchCount(compiledAndQuery)
        val diagnosticCounts = listOf(
            "quantum", "spin", "\"quantum\" \"spin\"", "\"quantum\" AND \"spin\"",
        ).associateWith(::matchCount)
        assertEquals(
            "FTS4 AND expression did not match indexed annotation text: $compiledAndQuery / $noteBody; variants=$diagnosticCounts",
            1,
            rawMatchCount,
        )
        assertEquals("note-1", search.search("quantum spin").single().annotationId)
        val blankIndexCount = database.openHelper.readableDatabase.query(
            "SELECT COUNT(*) FROM library_search_meta WHERE annotationId = 'blank-1'",
        ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertEquals(0, blankIndexCount)

        database.annotationDao().put(
            ReaderAnnotationEntity("annotations", "note-1", "Updated quotation", "Revised thought", 2, 10),
        )
        assertTrue(search.search("spin").isEmpty())
        assertEquals("note-1", search.search("revised").single().annotationId)

        database.annotationDao().put(
            ReaderAnnotationEntity("annotations", "highlight-1", "", "", null, 11, deleted = true),
        )
        assertTrue(search.search("entanglement").isEmpty())
    }

    @Test fun annotationSearchResultsUseTheCurrentArticleTitleWithoutIndexingItAsNoteText() = runBlocking {
        database.articleDao().upsertArticle(article("renamed", "Old title", "Article body."))
        database.annotationDao().put(
            ReaderAnnotationEntity("renamed", "note", "Selected quotation", "Private note", 1, 10),
        )

        database.articleDao().upsertArticle(article("renamed", "New title", "Article body."))

        val annotation = search.search("quotation").single { it.annotationId == "note" }
        assertEquals("New title", annotation.articleTitle)
        assertTrue(search.search("new").none { it.annotationId == "note" })
        assertEquals(LibrarySearchKind.NOTE, annotation.kind)
    }

    @Test fun articleEditsArchiveRestoreAndDeleteStayConsistentWithTheIndex() = runBlocking {
        database.articleDao().upsertArticle(article("mutable", "Mutable", "Cobalt sky."))
        assertEquals(1, search.search("cobalt").size)

        database.articleDao().upsertArticle(article("mutable", "Mutable", "Amber sky."))
        assertTrue(search.search("cobalt").isEmpty())
        assertEquals(1, search.search("amber").size)

        database.articleDao().archiveArticle("mutable", 1234L)
        assertEquals(1234L, search.search("amber").single().archivedAt)
        database.articleDao().restoreArticle("mutable")
        assertNull(search.search("amber").single().archivedAt)

        database.articleDao().deleteArticle("mutable")
        assertTrue(search.search("amber").isEmpty())
    }

    @Test fun searchDoesNotExposeAnotherAccountsSyncPayloads() = runBlocking {
        database.syncDao().append(
            SyncOutboxEntity(
                operationId = "remote-op",
                accountId = "other-account",
                articleId = "remote-article",
                revision = 1,
                fieldsJson = "{\"title\":\"accountsecret phrase\"}",
                createdAt = 1,
            ),
        )
        database.syncDao().putState(
            SyncFieldStateEntity(
                accountId = "other-account",
                articleId = "remote-article",
                field = "title",
                revision = 1,
                operationId = "remote-op",
                valueJson = "accountsecret phrase",
            ),
        )

        assertTrue(search.search("accountsecret").isEmpty())
    }

    @Test fun rebuildRecoversTheDerivedIndexWithoutChangingSourceRecords() = runBlocking {
        database.articleDao().upsertArticle(article("rebuild", "Rebuildable", "Persistent orchid content."))
        database.annotationDao().put(
            ReaderAnnotationEntity("rebuild", "note", "Orchid quotation", "Local note", 1, 20),
        )
        database.openHelper.writableDatabase.execSQL("DROP TABLE library_search_fts")
        database.openHelper.writableDatabase.execSQL("DROP TABLE library_search_meta")

        search.rebuild()

        assertEquals(1, search.search("persistent").size)
        assertEquals(LibrarySearchKind.NOTE, search.search("quotation").single().kind)
        assertEquals("Rebuildable", database.articleDao().getArticle("rebuild")?.title)
        assertEquals(
            "Persistent orchid content.",
            database.articleDao().getArticle("rebuild")?.primaryMarkdown,
        )
    }

    @Test fun streamsLargeLibrariesIntoBoundedTopResultsAndHandlesEmptyQueries() = runBlocking {
        val sql = """
            INSERT INTO articles (
                id, url, title, author, excerpt, sourceKind, snapshotFile,
                primaryMarkdown, primaryProcessor, createdAt, error, archivedAt,
                isRead, readProgress, lastOpenedAt, contentRevision, isFavorite
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """.trimIndent()
        withContext(Dispatchers.IO) {
            database.runInTransaction {
                val db = database.openHelper.writableDatabase
                repeat(5_000) { index ->
                db.execSQL(
                    sql,
                    arrayOf<Any?>(
                        "bulk-$index", "https://example.com/bulk-$index",
                        if (index == 17) "Needle title" else "Article $index",
                        "NOUS", null, "link", null, "A shared needle phrase for search.",
                        "test", index.toLong(), null, null, 0, 0f, null, 0L, 0,
                    ),
                )
                }
            }
        }

        assertTrue(search.search("   ").isEmpty())
        val results = search.search("needle", limit = 10)
        assertEquals(10, results.size)
        assertEquals("bulk-17", results.first().articleId)
    }

    @Test fun userInputIsTokenizedAndCannotInjectFtsOperators() {
        assertEquals("\"hello\" \"OR\" \"world\"", LibrarySearchQuery.compile("hello OR world"))
        assertEquals("\"OR\" \"NOT\" \"NEAR\"", LibrarySearchQuery.compile("OR NOT NEAR"))
        assertEquals("\"echo\"", LibrarySearchQuery.compile("echo echo"))
        assertEquals("\"echo\"", LibrarySearchQuery.compile("echo ECHO"))
        val multilingual = LibrarySearchQuery.compile("café 東京").orEmpty()
        assertTrue(multilingual.contains("café") && multilingual.contains("東京"))
        assertNull(LibrarySearchQuery.compile("   !!!   "))
        assertNull(LibrarySearchQuery.compile("x".repeat(257)))
        assertNull(LibrarySearchQuery.compile((1..13).joinToString(" ") { "term$it" }))
        assertFalse(LibrarySearchQuery.compile("OR NOT NEAR").orEmpty().contains(" OR "))
    }

    private fun article(
        id: String,
        title: String,
        markdown: String,
        createdAt: Long = 1L,
    ) = ArticleEntity(
        id = id,
        url = "https://example.com/$id",
        title = title,
        author = "NOUS",
        excerpt = null,
        sourceKind = "link",
        snapshotFile = null,
        primaryMarkdown = markdown,
        primaryProcessor = "test",
        createdAt = createdAt,
    )
}
