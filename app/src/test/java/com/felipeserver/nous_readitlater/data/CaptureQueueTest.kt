package com.felipeserver.nous_readitlater.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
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
import org.robolectric.annotation.SQLiteMode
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
                sqlite.execSQL("DROP TABLE late_media_outbox")
                sqlite.execSQL("DROP TABLE offline_media_jobs")
                sqlite.execSQL("DROP TABLE capture_queue")
                sqlite.stripPostV11ArticleColumns()
                sqlite.version = 5
            }
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_5_6, ArticleDatabase.MIGRATION_6_7, ArticleDatabase.MIGRATION_7_8, ArticleDatabase.MIGRATION_8_9, ArticleDatabase.MIGRATION_9_10, ArticleDatabase.MIGRATION_10_11, ArticleDatabase.MIGRATION_11_12, ArticleDatabase.MIGRATION_12_13, ArticleDatabase.MIGRATION_13_14, ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16).build()
            assertEquals("Existing article", db.articleDao().getArticle(id)?.primaryMarkdown)
            val item = CaptureQueue(db.captureQueueDao()).enqueue("New capture")
            assertEquals("pending", db.captureQueueDao().get(item)?.status)
            assertEquals(1, db.articleDao().allArticles().size)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @SQLiteMode(SQLiteMode.Mode.NATIVE)
    @Test fun migrationFromHistoricalRoadmapV6PreservesLibraryAndRecoversQueue() = runBlocking(Dispatchers.IO) {
        val name = "roadmap-v6-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val articleId = repository(db).captureSharedContent("Existing article")
            val original = requireNotNull(db.articleDao().getArticle(articleId))
            db.articleDao().setReadingProgress(articleId, .6f, 123L)
            db.annotationDao().put(ReaderAnnotationEntity(articleId, "note", "Existing", "Keep this note", 0, 99L))
            // Reconstruct the exact v6 table from test/folio-roadmap
            // 1325a5c40ae4dd241392974cd51bc17ef58611fc, confirmed by crash log.
            // This is a historical schema fixture, not a copy of Felipe's DB.
            db.close()
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sqlite ->
                sqlite.execSQL("DROP TABLE late_media_outbox")
                sqlite.execSQL("DROP TABLE offline_media_jobs")
                sqlite.execSQL("DROP TABLE capture_queue")
                sqlite.execSQL("CREATE TABLE IF NOT EXISTS capture_queue (id TEXT NOT NULL PRIMARY KEY, rawText TEXT, title TEXT NOT NULL, requiresNetwork INTEGER NOT NULL, state TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, attempts INTEGER NOT NULL, token TEXT, articleId TEXT, error TEXT)")
                sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_capture_queue_state_createdAt ON capture_queue(state, createdAt)")
                val states = listOf("queued", "processing", "downloading", "extracting", "saving", "failed", "saved", "cancelled")
                states.forEachIndexed { index, state ->
                    val terminal = state == "saved" || state == "cancelled"
                    val values = android.content.ContentValues().apply {
                        put("id", state)
                        if (terminal) putNull("rawText") else put("rawText", "Payload $state")
                        put("title", "Title $state")
                        put("requiresNetwork", 0)
                        put("state", state)
                        put("createdAt", index.toLong())
                        put("updatedAt", 100L + index)
                        put("attempts", index)
                        put("token", "old-lease")
                        if (state == "saved") put("articleId", articleId) else putNull("articleId")
                        if (state == "failed") put("error", "offline") else putNull("error")
                    }
                    assertTrue("Fixture insert must succeed", sqlite.insertOrThrow("capture_queue", null, values) >= 0L)
                }
                sqlite.rawQuery("SELECT COUNT(*) FROM capture_queue WHERE state IN ('queued','processing','downloading','extracting','saving') AND rawText IS NOT NULL", null).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("Historical fixture must contain active rows before migration", 5, cursor.getInt(0))
                }
                sqlite.stripPostV11ArticleColumns()
                sqlite.version = 6
            }
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_6_7, ArticleDatabase.MIGRATION_7_8, ArticleDatabase.MIGRATION_8_9, ArticleDatabase.MIGRATION_9_10, ArticleDatabase.MIGRATION_10_11, ArticleDatabase.MIGRATION_11_12, ArticleDatabase.MIGRATION_12_13, ArticleDatabase.MIGRATION_13_14, ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16).build()
            val dao = db.captureQueueDao()
            val migrated = requireNotNull(db.articleDao().getArticle(articleId))
            assertEquals(original.primaryMarkdown, migrated.primaryMarkdown)
            assertEquals(.6f, migrated.readProgress)
            assertEquals(123L, migrated.lastOpenedAt)
            assertEquals("Keep this note", db.annotationDao().get(articleId, "note")?.note)
            val recoverable = listOf("queued", "processing", "downloading", "extracting", "saving")
            assertEquals(recoverable, dao.recoverableIds(20))
            recoverable.forEachIndexed { index, state ->
                val row = requireNotNull(dao.get(state))
                assertEquals("pending", row.status)
                assertEquals("Payload $state", row.payload)
                assertEquals(index.toLong(), row.createdAt)
                assertEquals(index, row.attempts)
                assertNull(row.lease)
            }
            assertEquals("failed", dao.get("failed")?.status)
            assertEquals("Payload failed", dao.get("failed")?.payload)
            assertEquals(articleId, dao.get("saved")?.articleId)
            assertEquals("saved", dao.get("saved")?.status)
            assertEquals("cancelled", dao.get("cancelled")?.status)
            assertNull(dao.get("saved")?.payload)
            assertNull(dao.get("cancelled")?.payload)
            assertNull(dao.get("saved")?.lease)
            assertEquals(1, db.articleDao().allArticles().size)
            // Recovered active work actually commits once, without duplicating
            // the existing library. Terminal rows stay terminal.
            val result = requireNotNull(repository(db).captureQueued("processing"))
            assertEquals("saved", result.status)
            assertEquals("Payload processing", db.articleDao().getArticle(result.articleId!!)?.primaryMarkdown)
            assertEquals(result.articleId, repository(db).captureQueued("processing")?.articleId)
            assertEquals(2, db.articleDao().allArticles().size)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun migrationFromCanonicalV6PreservesCurrentQueueWithoutRebuilding() = runBlocking(Dispatchers.IO) {
        val name = "main-v6-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val id = CaptureQueue(db.captureQueueDao()).enqueue("Current payload")
            db.captureQueueDao().begin(id, "current-lease")
            val before = db.captureQueueDao().get(id)
            db.close()
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sqlite ->
                sqlite.execSQL("DROP TABLE late_media_outbox")
                sqlite.execSQL("DROP TABLE offline_media_jobs")
                sqlite.execSQL("CREATE TABLE capture_queue_old (id TEXT NOT NULL PRIMARY KEY, payload TEXT, status TEXT NOT NULL, createdAt INTEGER NOT NULL, attempts INTEGER NOT NULL, lease TEXT, articleId TEXT)")
                sqlite.execSQL("INSERT INTO capture_queue_old SELECT id, payload, status, createdAt, attempts, lease, articleId FROM capture_queue")
                sqlite.execSQL("DROP TABLE capture_queue")
                sqlite.execSQL("ALTER TABLE capture_queue_old RENAME TO capture_queue")
                sqlite.execSQL("CREATE INDEX index_capture_queue_status_createdAt ON capture_queue(status, createdAt)")
                sqlite.stripPostV11ArticleColumns()
                sqlite.version = 6
            }
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_6_7, ArticleDatabase.MIGRATION_7_8, ArticleDatabase.MIGRATION_8_9, ArticleDatabase.MIGRATION_9_10, ArticleDatabase.MIGRATION_10_11, ArticleDatabase.MIGRATION_11_12, ArticleDatabase.MIGRATION_12_13, ArticleDatabase.MIGRATION_13_14, ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16).build()
            assertEquals(before, db.captureQueueDao().get(id))
            assertEquals(listOf(id), db.captureQueueDao().recoverableIds(20))
            assertTrue(db.offlineMediaDao().pending("", 20).isEmpty())
        } finally { db.close(); context.deleteDatabase(name) }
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

    @Test fun browserRequiredCaptureDoesNotCreateArticleOrRetryWithoutUser() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val url = "https://example.com/dynamic"
        val processor = object : ArticleProcessor {
            override val id = ProcessorId.KLEAD
            override val version = "test"
            override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
                throw com.felipeserver.nous_readitlater.processing.CaptureRejectedException(
                    com.felipeserver.nous_readitlater.processing.CaptureRejection.BrowserRequired)
            }
        }
        val repo = repository(db, object : HtmlFetcher {
            override suspend fun fetch(url: String) = FetchedHtml("<html><p>Loading...</p></html>", url)
        }, listOf(processor))
        try {
            val rejected = runCatching { repo.captureSharedContent(url) }.exceptionOrNull()
            assertTrue(rejected is com.felipeserver.nous_readitlater.processing.CaptureRejectedException)
            val id = CaptureQueue(db.captureQueueDao()).enqueue(url)
            val result = requireNotNull(repo.captureQueued(id, retryTransient = true))
            assertEquals("failed", result.status)
            assertEquals(url, result.payload)
            assertEquals("browser_required", result.failureCode)
            assertEquals("browser_required", db.captureQueueDao().observeOutstanding(5, 0).first().single().failureCode)
            assertNull(result.articleId)
            assertTrue(db.articleDao().allArticles().isEmpty())
        } finally { db.close() }
    }


    @Test fun selectedBrowserTextPreservesEmbeddedUrlsWithoutFetching() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        var fetches = 0
        val repo = repository(db, object : HtmlFetcher {
            override suspend fun fetch(url: String): FetchedHtml {
                fetches++
                throw IOException("unexpected network")
            }
        })
        try {
            val selected = "  Rendered passage\n\nSee https://example.com/reference for details.  "
            val id = repo.captureSelectedText(selected)
            val article = requireNotNull(db.articleDao().getArticle(id))
            assertEquals(selected, article.primaryMarkdown)
            assertEquals("text", article.sourceKind)
            assertNull(article.url)
            assertNull(article.snapshotFile)
            assertEquals(0, fetches)
            assertTrue(runCatching { repo.captureSelectedText("   ") }.isFailure)
            assertTrue(runCatching { repo.captureSelectedText("é".repeat(300_000)) }.isFailure)
            assertEquals(1, db.articleDao().allArticles().size)
            assertTrue(runCatching { repo.captureSharedContent("https://example.com/article") }.isFailure)
            assertEquals(1, fetches)
            assertEquals(1, db.articleDao().allArticles().size)
        } finally { db.close() }
    }


    @Test fun selectedModeSurvivesReopenAndCommitsOnceWithoutNetwork() = runBlocking(Dispatchers.IO) {
        val name = "selected-mode-${UUID.randomUUID()}.db"
        val text = "  Selected text with https://example.com/reference.  "
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val id = CaptureQueue(db.captureQueueDao()).enqueue(text, selectedText = true)
            db.captureQueueDao().begin(id, "interrupted")
            db.close()
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
            assertTrue(requireNotNull(db.captureQueueDao().get(id)).selectedText)
            val scheduled = mutableListOf<Boolean>()
            CaptureQueueDispatcher(db.captureQueueDao()) { _, network -> scheduled += network }.repair()
            assertEquals(listOf(false), scheduled)
            val result = requireNotNull(repository(db).captureQueued(id))
            assertEquals("saved", result.status)
            assertNull(result.payload)
            assertEquals(text, db.articleDao().getArticle(result.articleId!!)?.primaryMarkdown)
            assertEquals(result.articleId, repository(db).captureQueued(id)?.articleId)
            assertEquals(1, db.articleDao().allArticles().size)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun migrationFromV8PreservesQueueAndExistingArticle() = runBlocking(Dispatchers.IO) {
        val name = "queue-v8-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val article = repository(db).captureSharedContent("Existing article")
            val id = CaptureQueue(db.captureQueueDao()).enqueue("https://example.com/old")
            db.captureQueueDao().begin(id, "old-lease")
            val before = db.captureQueueDao().get(id)
            db.close()
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sqlite ->
                sqlite.execSQL("CREATE TABLE capture_queue_old (id TEXT NOT NULL PRIMARY KEY, payload TEXT, status TEXT NOT NULL, createdAt INTEGER NOT NULL, attempts INTEGER NOT NULL, lease TEXT, articleId TEXT)")
                sqlite.execSQL("INSERT INTO capture_queue_old SELECT id, payload, status, createdAt, attempts, lease, articleId FROM capture_queue")
                sqlite.execSQL("DROP TABLE capture_queue")
                sqlite.execSQL("ALTER TABLE capture_queue_old RENAME TO capture_queue")
                sqlite.execSQL("CREATE INDEX index_capture_queue_status_createdAt ON capture_queue(status, createdAt)")
                sqlite.stripPostV11ArticleColumns()
                sqlite.version = 8
            }
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_8_9, ArticleDatabase.MIGRATION_9_10, ArticleDatabase.MIGRATION_10_11, ArticleDatabase.MIGRATION_11_12, ArticleDatabase.MIGRATION_12_13, ArticleDatabase.MIGRATION_13_14, ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16).build()
            assertEquals(before, db.captureQueueDao().get(id))
            assertFalse(requireNotNull(db.captureQueueDao().get(id)).selectedText)
            assertEquals("Existing article", db.articleDao().getArticle(article)?.primaryMarkdown)
            val scheduled = mutableListOf<Boolean>()
            CaptureQueueDispatcher(db.captureQueueDao()) { _, network -> scheduled += network }.repair()
            assertEquals(listOf(true), scheduled)
        } finally { db.close(); context.deleteDatabase(name) }
    }


    @Test fun diagnosticSurvivesReopenAndClearsOnRetryOrCancel() = runBlocking(Dispatchers.IO) {
        val name = "capture-diagnostic-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val id = CaptureQueue(db.captureQueueDao()).enqueue("https://example.com/private")
            val repo = repository(db, object : HtmlFetcher {
                override suspend fun fetch(url: String): FetchedHtml = throw CaptureHttpException(403)
            })
            assertEquals("access_required", repo.captureQueued(id, retryTransient = true)?.failureCode)
            db.close()
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
            val dao = db.captureQueueDao()
            assertEquals("access_required", dao.get(id)?.failureCode)
            assertEquals(1, dao.retry(id))
            assertNull(dao.get(id)?.failureCode)
            assertEquals(1, dao.begin(id, "new"))
            assertEquals(0, dao.fail(id, "stale", "browser_required"))
            assertNull(dao.get(id)?.failureCode)
            assertEquals(1, dao.fail(id, "new", "empty_body"))
            assertEquals(1, dao.cancel(id))
            assertNull(dao.get(id)?.failureCode)
            assertNull(dao.get(id)?.payload)
            assertNull(CaptureFailureCode.fromStored("unknown"))
            assertNull(CaptureFailureCode.fromFailure(IOException("private diagnostic")))
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun migrationFromV9PreservesSelectedTextAndHistoricalFailures() = runBlocking(Dispatchers.IO) {
        val name = "queue-v9-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        try {
            val id = CaptureQueue(db.captureQueueDao()).enqueue("Selected https://example.com/ref", selectedText = true)
            db.captureQueueDao().begin(id, "attempt")
            db.captureQueueDao().fail(id, "attempt")
            val before = db.captureQueueDao().get(id)
            db.close()
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sqlite ->
                sqlite.execSQL("CREATE TABLE capture_queue_old (id TEXT NOT NULL PRIMARY KEY, payload TEXT, status TEXT NOT NULL, createdAt INTEGER NOT NULL, attempts INTEGER NOT NULL, lease TEXT, articleId TEXT, selectedText INTEGER NOT NULL DEFAULT 0)")
                sqlite.execSQL("INSERT INTO capture_queue_old SELECT id, payload, status, createdAt, attempts, lease, articleId, selectedText FROM capture_queue")
                sqlite.execSQL("DROP TABLE capture_queue")
                sqlite.execSQL("ALTER TABLE capture_queue_old RENAME TO capture_queue")
                sqlite.execSQL("CREATE INDEX index_capture_queue_status_createdAt ON capture_queue(status, createdAt)")
                sqlite.stripPostV11ArticleColumns()
                sqlite.version = 9
            }
            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_9_10, ArticleDatabase.MIGRATION_10_11, ArticleDatabase.MIGRATION_11_12, ArticleDatabase.MIGRATION_12_13, ArticleDatabase.MIGRATION_13_14, ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16).build()
            val row = requireNotNull(db.captureQueueDao().get(id))
            assertEquals(before, row)
            assertTrue(row.selectedText)
            assertNull(row.failureCode)
        } finally { db.close(); context.deleteDatabase(name) }
    }


    @Test fun equivalentOriginsReuseExistingArticleButOpaqueSuffixRemainsDistinct() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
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
        try {
            val oldUrl = "HTTPS://Example.COM:443/Article?ref=A&x=1#Section"
            val first = repo.captureSharedContent(oldUrl)
            db.articleDao().setReadingProgress(first, .6f, 123L)
            assertEquals(first, repo.captureSharedContent("https://example.com/Article?ref=A&x=1#Section"))
            assertEquals(first, repo.captureSharedContent("https://EXAMPLE.com:443/Article?ref=A&x=1#Section"))
            assertEquals(1, fetches)
            assertEquals(oldUrl, db.articleDao().getArticle(first)?.url)
            assertEquals(.6f, db.articleDao().getArticle(first)?.readProgress)
            val distinct = listOf(
                "https://example.com/article?ref=A&x=1#Section",
                "https://example.com/Article?ref=a&x=1#Section",
                "https://example.com/Article?x=1&ref=A#Section",
                "https://example.com/Article?ref=A&x=1#section",
                "https://example.com:8443/Article?ref=A&x=1#Section",
                "http://example.com/Article?ref=A&x=1#Section",
                "https://example.com.evil.test/Article?ref=A&x=1#Section",
                "https://example.com/%41rticle?ref=A&x=1#Section",
            )
            val ids = distinct.map { repo.captureSharedContent(it) }
            assertEquals(distinct.size, ids.distinct().size)
            assertFalse(first in ids)
            assertEquals(distinct.size + 1, fetches)
        } finally { db.close() }
    }


    @Test fun snapshotCleanupPreservesRoomReferencesAndCorruptionDoesNotChangeArticle() = runBlocking(Dispatchers.IO) {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val directory = java.io.File(context.filesDir, "capture-snapshots")
        val store = HtmlSnapshotStore(directory)
        val orphanId = UUID.randomUUID().toString()
        val orphanName = store.write(orphanId, "<p>Interrupted capture</p>")
        val orphan = java.io.File(directory, orphanName)
        val files = mutableListOf(orphanName)
        try {
            val repo = repository(db, object : HtmlFetcher {
                override suspend fun fetch(url: String) = FetchedHtml("<p>Original HTML</p>", url)
            }, listOf(object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String) = ProcessingOutput("Saved body")
            }))
            val id = repo.captureSharedContent("https://example.com/snapshot")
            val original = requireNotNull(db.articleDao().getArticle(id))
            val snapshotName = requireNotNull(original.snapshotFile)
            files += snapshotName
            val snapshot = java.io.File(directory, snapshotName)
            val old = System.currentTimeMillis() - HtmlSnapshotStore.GRACE_MILLIS - 1000
            assertTrue(orphan.setLastModified(old))
            assertTrue(snapshot.setLastModified(old))
            db.articleDao().setReadingProgress(id, .6f, 123L)
            db.annotationDao().put(ReaderAnnotationEntity(id, "note", "Saved", "Keep note", 0, 99L))
            val before = requireNotNull(db.articleDao().getArticle(id))
            repo.cleanupSnapshots()
            assertFalse(orphan.exists())
            assertEquals("<p>Original HTML</p>", store.read(snapshotName))
            val alias = UUID.randomUUID().toString()
            db.articleDao().upsertArticle(original.copy(id = alias))
            repo.delete(alias)
            assertTrue(snapshot.isFile)
            snapshot.writeText("corrupt gzip")
            repo.ensurePreview(id)
            val failure = runCatching { repo.reprocess(id, ProcessorId.KLEAD) }.exceptionOrNull()
            assertTrue(failure is IllegalStateException)
            assertEquals(before, db.articleDao().getArticle(id))
            assertEquals("Keep note", db.annotationDao().get(id, "note")?.note)
            assertTrue(snapshot.isFile)
            repo.delete(id)
            assertFalse(snapshot.exists())
        } finally {
            db.close()
            files.forEach(store::delete)
        }
    }


    @Test fun reprocessRejectsConcurrentContentChangeButPreservesReadingUpdates() = runBlocking(Dispatchers.IO) {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val store = HtmlSnapshotStore(java.io.File(context.filesDir, "capture-snapshots"))
        val id = UUID.randomUUID().toString()
        val snapshot = store.write(id, "<p>Original HTML</p>")
        try {
            val dao = db.articleDao()
            val article = ArticleEntity(id, "https://example.com/reprocess", "Original title",
                null, null, "link", snapshot, "Original body", null, 42L)
            dao.upsertArticle(article)
            var changeContent = true
            val processor = object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
                    if (changeContent) dao.selectPrimary(article.id, "other", "Concurrent body")
                    else dao.setReadingProgress(article.id, .75f, 99L)
                    return ProcessingOutput("Reprocessed body", title = "Reprocessed title")
                }
            }
            val repo = repository(db, processors = listOf(processor))
            val failure = runCatching { repo.reprocess(id, ProcessorId.KLEAD) }.exceptionOrNull()
            assertTrue(failure is IllegalStateException)
            assertEquals("Concurrent body", dao.getArticle(id)?.primaryMarkdown)
            assertEquals("Original title", dao.getArticle(id)?.title)
            assertNull(dao.getResult(id, "klead"))
            changeContent = false
            repo.reprocess(id, ProcessorId.KLEAD)
            assertEquals("Concurrent body", dao.getArticle(id)?.primaryMarkdown)
            assertEquals("Reprocessed title", dao.getArticle(id)?.title)
            assertEquals("Reprocessed body", dao.getResult(id, "klead")?.markdown)
            assertEquals(.75f, dao.getArticle(id)!!.readProgress, 0f)
        } finally { db.close(); store.delete(snapshot) }
    }

    @Test fun articleContentRevisionTracksUpsertsButIgnoresReadingState() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val id = UUID.randomUUID().toString()
        val article = ArticleEntity(id, "https://example.com/content-revision", "Original title",
            null, null, "link", null, "Original body", null, 42L)
        try {
            val dao = db.articleDao()
            dao.upsertArticle(article)
            assertEquals(0L, dao.getArticle(id)?.contentRevision)

            val read = article.copy(isRead = true, readProgress = .5f)
            dao.upsertArticle(read)
            assertEquals(0L, dao.getArticle(id)?.contentRevision)

            dao.upsertArticle(read.copy(title = "Temporary title"))
            assertEquals(1L, dao.getArticle(id)?.contentRevision)
            dao.upsertArticle(read)
            assertEquals(2L, dao.getArticle(id)?.contentRevision)
            assertEquals(read.copy(contentRevision = 2L), dao.getArticle(id))
        } finally { db.close() }
    }

    @Test fun reprocessRejectsAbaContentChangeEvenWhenOriginalValuesAreRestored() = runBlocking(Dispatchers.IO) {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val store = HtmlSnapshotStore(java.io.File(context.filesDir, "capture-snapshots"))
        val id = UUID.randomUUID().toString()
        val snapshot = store.write(id, "<p>Original HTML</p>")
        try {
            val dao = db.articleDao()
            val article = ArticleEntity(id, "https://example.com/aba", "Original title",
                null, null, "link", snapshot, "Original body", "other", 42L)
            dao.upsertArticle(article)
            val initialRevision = requireNotNull(dao.getArticle(id)).contentRevision
            val processor = object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
                    dao.selectPrimary(id, "other", "Temporary body")
                    dao.selectPrimary(id, "other", "Original body")
                    return ProcessingOutput("Stale reprocessed body", title = "Stale title")
                }
            }
            val repo = repository(db, processors = listOf(processor))

            val failure = runCatching { repo.reprocess(id, ProcessorId.KLEAD) }.exceptionOrNull()

            assertTrue(failure is IllegalStateException)
            assertEquals(article, dao.getArticle(id)?.copy(contentRevision = article.contentRevision))
            assertEquals(initialRevision + 2L, dao.getArticle(id)?.contentRevision)
            assertNull(dao.getResult(id, "klead"))
        } finally { db.close(); store.delete(snapshot) }
    }

    @Test fun reprocessRejectsAbaVariantChangeEvenWhenOriginalValuesAreRestored() = runBlocking(Dispatchers.IO) {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val store = HtmlSnapshotStore(java.io.File(context.filesDir, "capture-snapshots"))
        val id = UUID.randomUUID().toString()
        val snapshot = store.write(id, "<p>Original HTML</p>")
        val previous = ProcessingResultEntity(
            id, "klead", "v1", "Original variant", "Original title", null, null, "", null, 42L,
        )
        try {
            val dao = db.articleDao()
            dao.upsertArticle(ArticleEntity(id, "https://example.com/variant-aba", "Original article",
                null, null, "link", snapshot, "Original body", null, 42L))
            dao.upsertResult(previous)
            val processor = object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
                    dao.upsertResult(previous.copy(markdown = "Temporary variant", updatedAt = 43L))
                    dao.upsertResult(previous)
                    return ProcessingOutput("Stale reprocessed body", title = "Stale title")
                }
            }
            val repo = repository(db, processors = listOf(processor))

            val failure = runCatching { repo.reprocess(id, ProcessorId.KLEAD) }.exceptionOrNull()

            assertTrue(failure is IllegalStateException)
            assertEquals(previous, dao.getResult(id, "klead")?.copy(mutationRevision = 0L))
            assertEquals(2L, dao.getResult(id, "klead")?.mutationRevision)
            assertEquals("Original article", dao.getArticle(id)?.title)
        } finally { db.close(); store.delete(snapshot) }
    }

    @Test fun migrationFromV11AddsContentRevisionAndFavoriteWithoutChangingArticles() = runBlocking(Dispatchers.IO) {
        val name = "content-revision-migration-" + UUID.randomUUID() + ".db"
        var db = Room.databaseBuilder(context, ArticleDatabase::class.java, name).build()
        val id = UUID.randomUUID().toString()
        val snapshot = UUID.randomUUID().toString() + ".html.gz"
        val article = ArticleEntity(id, "https://example.com/migration", "Preserved title",
            "Author", "Excerpt", "link", snapshot, "Preserved body", "klead", 42L)
        val result = ProcessingResultEntity(
            id, "klead", "v1", "Preserved result", "Preserved result title", "Author", "Excerpt", "[]", null, 42L,
        )
        try {
            db.articleDao().upsertArticle(article)
            db.articleDao().upsertResult(result)
            db.close()

            val raw = SQLiteDatabase.openDatabase(
                context.getDatabasePath(name).absolutePath, null, SQLiteDatabase.OPEN_READWRITE,
            )
            try {
                raw.stripPostV11ArticleColumns()
                raw.execSQL("PRAGMA user_version = 11")
            } finally {
                raw.close()
            }

            db = Room.databaseBuilder(context, ArticleDatabase::class.java, name)
                .addMigrations(ArticleDatabase.MIGRATION_11_12, ArticleDatabase.MIGRATION_12_13, ArticleDatabase.MIGRATION_13_14, ArticleDatabase.MIGRATION_14_15, ArticleDatabase.MIGRATION_15_16)
                .build()
            val migrated = requireNotNull(db.articleDao().getArticle(id))
            assertEquals(article, migrated)
            assertEquals(result, db.articleDao().getResult(id, "klead"))
            db.articleDao().selectPrimary(id, "klead", "Updated body")
            assertEquals(1L, db.articleDao().getArticle(id)?.contentRevision)
            db.articleDao().upsertResult(result.copy(markdown = "Updated result", updatedAt = 43L))
            assertEquals(1L, db.articleDao().getResult(id, "klead")?.mutationRevision)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun reprocessAfterConcurrentDeletionDoesNotRecreateArticleOrVariant() = runBlocking(Dispatchers.IO) {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val store = HtmlSnapshotStore(java.io.File(context.filesDir, "capture-snapshots"))
        val id = UUID.randomUUID().toString()
        val snapshot = store.write(id, "<p>Original HTML</p>")
        try {
            val dao = db.articleDao()
            dao.upsertArticle(ArticleEntity(id, "https://example.com/deleted", "Original title",
                null, null, "link", snapshot, "Original body", null, 42L))
            val processor = object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
                    dao.deleteArticle(id)
                    return ProcessingOutput("Late body")
                }
            }
            val repo = repository(db, processors = listOf(processor))
            assertTrue(runCatching { repo.reprocess(id, ProcessorId.KLEAD) }.exceptionOrNull() is IllegalStateException)
            assertNull(dao.getArticle(id))
            assertNull(dao.getResult(id, "klead"))
        } finally { db.close(); store.delete(snapshot) }
    }


    @Test fun reprocessAndSelectPublishesOneRevisionAndPreservesConcurrentReadingState() = runBlocking(Dispatchers.IO) {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val store = HtmlSnapshotStore(java.io.File(context.filesDir, "capture-snapshots"))
        val articleId = UUID.randomUUID().toString()
        val snapshot = store.write(articleId, "<p>Original HTML</p>")
        try {
            val dao = db.articleDao()
            dao.upsertArticle(ArticleEntity(articleId, "https://example.com/atomic", "Original title",
                "Original author", null, "link", snapshot, "Original body", "other", 42L))
            var concurrentChange = false
            val processor = object : ArticleProcessor {
                override val id = ProcessorId.KLEAD
                override val version = "test"
                override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
                    if (concurrentChange) dao.selectPrimary(articleId = articleId, processorId = "other", markdown = "Newer body")
                    else dao.setReadingProgress(articleId, .8f, 99L)
                    return ProcessingOutput("Reprocessed body", title = "Reprocessed title")
                }
            }
            val repo = repository(db, processors = listOf(processor))
            val account = "test-account"
            repo.beginSync(account)
            val baseline = repo.readPendingSync(account)
            repo.acknowledgeSync(account, baseline.map { it.operationId })
            repo.reprocess(articleId, ProcessorId.KLEAD, selectResult = true)
            val result = requireNotNull(dao.getArticle(articleId))
            assertEquals("klead", result.primaryProcessor)
            assertEquals("Reprocessed body", result.primaryMarkdown)
            assertEquals("Reprocessed title", result.title)
            assertEquals("Original author", result.author)
            assertEquals(.8f, result.readProgress, 0f)
            val change = repo.readPendingSync(account).single()
            assertEquals(mapOf("primaryMarkdown" to "Reprocessed body", "primaryProcessor" to "klead",
                "title" to "Reprocessed title"), change.fields)
            val states = db.syncDao().states(account, articleId).associateBy { it.field }
            for (field in change.fields.keys) assertEquals(change.operationId, states[field]?.operationId)
            concurrentChange = true
            assertTrue(runCatching { repo.reprocess(articleId, ProcessorId.KLEAD, selectResult = true) }.exceptionOrNull() is IllegalStateException)
            assertEquals("Newer body", dao.getArticle(articleId)?.primaryMarkdown)
            assertEquals(listOf(change), repo.readPendingSync(account))
        } finally { db.close(); store.delete(snapshot) }
    }

}
