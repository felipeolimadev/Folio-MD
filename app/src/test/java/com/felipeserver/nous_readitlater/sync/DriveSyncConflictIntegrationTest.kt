package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DriveSyncConflictIntegrationTest {
    @get:Rule val temporary = TemporaryFolder()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val account = "shared-google-subject"

    private class MemoryDrive : DriveSyncTransport {
        val objects = linkedMapOf<String, Pair<String, ByteArray>>()
        private var reserved = 0
        override suspend fun generateId() = "object-${++reserved}"
        override suspend fun create(id: String, name: String, mime: String, bytes: ByteArray) {
            if (id in objects) throw DriveApiException(409, "exists")
            objects[id] = name to bytes.copyOf()
        }
        override suspend fun get(id: String): ByteArray = requireNotNull(objects[id]).second.copyOf()
        override suspend fun startCursor() = objects.size.toString()
        override suspend fun listFiles(page: String?) =
            DriveFilePage(objects.map { (id, item) -> DriveFileRef(id, item.first) }, null)
        override suspend fun findFile(name: String): DriveFileRef? =
            objects.entries.firstOrNull { it.value.first == name }?.let { DriveFileRef(it.key, name) }
        override suspend fun changes(cursor: String) = DriveChangePage(
            objects.entries.drop(cursor.toInt()).map { DriveChangeRef(it.key, it.value.first, false) },
            null, objects.size.toString(),
        )
    }

    private fun article(id: String) = ArticleEntity(
        id, "https://example.com/$id", "Original title", null, null,
        "link", null, "# Original body", null, 1L,
    )

    private data class Device(
        val db: ArticleDatabase,
        val repository: ArticleRepository,
        val engine: DriveSyncEngine,
    )

    private fun device(id: String, drive: MemoryDrive): Device {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val directory = temporary.newFolder(id)
        fun prefs(name: String) = context.getSharedPreferences("$id-$name", Context.MODE_PRIVATE)
        val media = SyncMediaStore(context, directory)
        val repository = ArticleRepository(
            context, db.articleDao(), emptyList(), database = db,
            syncPreferences = prefs("binding"), syncMediaStore = media,
        )
        val engine = DriveSyncEngine(
            context, account, drive, repository = repository, media = media,
            state = prefs("engine"), root = File(directory, "drive"),
        )
        return Device(db, repository, engine)
    }

    @Test fun independentFieldsConvergeAcrossTwoOfflineDevices() = runBlocking {
        val drive = MemoryDrive()
        val a = device("independent-a", drive)
        val b = device("independent-b", drive)
        val id = UUID.randomUUID().toString()
        try {
            a.db.articleDao().upsertArticle(article(id))
            a.repository.beginSync(account)
            b.repository.beginSync(account)
            a.engine.sync()
            b.engine.sync()
            assertEquals("Original title", b.db.articleDao().getArticle(id)?.title)

            // Both devices edit offline from the same baseline and revision.
            a.repository.archive(id)
            b.repository.setRead(id, true)
            assertEquals(2L, a.db.syncDao().clock(account))
            assertEquals(2L, b.db.syncDao().clock(account))
            b.repository.setFavorite(id, true)
            b.repository.setFavorite(id, true) // idempotent: no second outbox operation
            assertEquals(3L, b.db.syncDao().clock(account))
            assertEquals("true", b.repository.readPendingSync(account).single { "isFavorite" in it.fields }.fields["isFavorite"])

            a.engine.sync()
            b.engine.sync()
            a.engine.sync()

            for (device in listOf(a, b)) {
                val merged = requireNotNull(device.db.articleDao().getArticle(id))
                assertNotNull(merged.archivedAt)
                assertTrue(merged.isRead)
                assertTrue(merged.isFavorite)
                assertEquals(0L, merged.contentRevision)
                assertTrue(device.repository.readPendingSync(account).isEmpty())
            }
            assertEquals(
                a.db.articleDao().getArticle(id)?.archivedAt,
                b.db.articleDao().getArticle(id)?.archivedAt,
            )
        } finally {
            a.db.close()
            b.db.close()
        }
    }

    @Test fun highlightColorPersistsWithCommentAndConvergesAcrossIndependentLibraries() = runBlocking {
        val drive = MemoryDrive()
        val a = device("highlight-color-a", drive)
        val b = device("highlight-color-b", drive)
        val id = UUID.randomUUID().toString()
        try {
            a.db.articleDao().upsertArticle(article(id))
            a.repository.beginSync(account)
            b.repository.beginSync(account)
            a.engine.sync()
            b.engine.sync()

            a.repository.saveAnnotation(id, "Quoted passage", "Initial comment", 2, "highlight-1")
            a.repository.setAnnotationHighlightColor(id, "highlight-1", "blue")
            a.repository.saveAnnotation(id, "Quoted passage", "Updated comment", 2, "highlight-1")
            val local = requireNotNull(a.db.annotationDao().get(id, "highlight-1"))
            assertEquals("blue", local.highlightColor)
            assertEquals("Quoted passage", local.quote)
            assertEquals("Updated comment", local.note)
            assertEquals(2, local.block)

            a.engine.sync()
            b.engine.sync()
            val remote = requireNotNull(b.db.annotationDao().get(id, "highlight-1"))
            assertEquals("blue", remote.highlightColor)
            assertEquals("Quoted passage", remote.quote)
            assertEquals("Updated comment", remote.note)

            // Concurrent color edits use the existing per-annotation LWW stamp and must converge.
            a.repository.setAnnotationHighlightColor(id, "highlight-1", "mint")
            b.repository.setAnnotationHighlightColor(id, "highlight-1", "rose")
            a.engine.sync()
            b.engine.sync()
            a.engine.sync()
            b.engine.sync()

            val finalA = requireNotNull(a.db.annotationDao().get(id, "highlight-1"))
            val finalB = requireNotNull(b.db.annotationDao().get(id, "highlight-1"))
            assertEquals(finalA.highlightColor, finalB.highlightColor)
            assertTrue(finalA.highlightColor == "mint" || finalA.highlightColor == "rose")
            assertEquals("Quoted passage", finalA.quote)
            assertEquals("Updated comment", finalA.note)
        } finally {
            a.db.close()
            b.db.close()
        }
    }

    @Test fun favoritePersistsAcrossDatabaseReopenAndIsIncludedInInitialSyncSnapshot() = runBlocking {
        val id = UUID.randomUUID().toString()
        val databaseFile = temporary.newFile("favorite-restart.db")
        val preferences = context.getSharedPreferences("favorite-restart-$id", Context.MODE_PRIVATE)
        val firstDb = Room.databaseBuilder(context, ArticleDatabase::class.java, databaseFile.absolutePath).build()
        try {
            firstDb.articleDao().upsertArticle(article(id))
            val firstRepository = ArticleRepository(
                context, firstDb.articleDao(), emptyList(), database = firstDb,
                syncPreferences = preferences,
            )
            firstRepository.setFavorite(id, true) // local-only changes are included by the first sync snapshot
            firstRepository.beginSync(account)
            val initial = firstRepository.readPendingSync(account)
            assertEquals(1, initial.size)
            assertEquals("true", initial.single().fields["isFavorite"])
            firstRepository.acknowledgeSync(account, initial.map { it.operationId })

            firstRepository.setFavorite(id, true)
            assertTrue(firstRepository.readPendingSync(account).isEmpty())
            firstRepository.setFavorite(id, false)
            firstRepository.setFavorite(id, true)
            val favoriteChanges = firstRepository.readPendingSync(account)
            assertEquals(2, favoriteChanges.size)
            assertEquals(listOf("false", "true"), favoriteChanges.map { it.fields["isFavorite"] })
            assertEquals(0L, firstDb.articleDao().getArticle(id)?.contentRevision)
        } finally {
            firstDb.close()
        }

        val reopened = Room.databaseBuilder(context, ArticleDatabase::class.java, databaseFile.absolutePath).build()
        try {
            assertTrue(reopened.articleDao().getArticle(id)?.isFavorite == true)
            assertEquals(0L, reopened.articleDao().getArticle(id)?.contentRevision)
            val reopenedRepository = ArticleRepository(
                context, reopened.articleDao(), emptyList(), database = reopened,
                syncPreferences = preferences,
            )
            assertTrue(reopenedRepository.observeArticles().first().single().isFavorite)
        } finally {
            reopened.close()
        }
    }

    @Test fun favoriteCanBeUnsetAndConvergesAcrossIndependentLibraries() = runBlocking {
        val drive = MemoryDrive()
        val a = device("favorite-unset-a", drive)
        val b = device("favorite-unset-b", drive)
        val id = UUID.randomUUID().toString()
        try {
            a.db.articleDao().upsertArticle(article(id))
            a.repository.beginSync(account)
            b.repository.beginSync(account)
            a.engine.sync()
            b.engine.sync()
            a.repository.setFavorite(id, true)
            a.engine.sync()
            b.engine.sync()
            assertTrue(a.db.articleDao().getArticle(id)?.isFavorite == true)
            assertTrue(b.db.articleDao().getArticle(id)?.isFavorite == true)

            b.repository.setFavorite(id, false)
            b.engine.sync()
            a.engine.sync()
            assertFalse(a.db.articleDao().getArticle(id)?.isFavorite == true)
            assertFalse(b.db.articleDao().getArticle(id)?.isFavorite == true)
            assertEquals(0L, a.db.articleDao().getArticle(id)?.contentRevision)
            assertEquals(0L, b.db.articleDao().getArticle(id)?.contentRevision)
        } finally {
            a.db.close()
            b.db.close()
        }
    }

    @Test fun tombstoneDominatesHighRevisionOfflineEditAndCannotResurrectArticle() = runBlocking {
        val drive = MemoryDrive()
        val a = device("tombstone-a", drive)
        val b = device("tombstone-b", drive)
        val id = UUID.randomUUID().toString()
        try {
            a.db.articleDao().upsertArticle(article(id))
            a.repository.beginSync(account)
            b.repository.beginSync(account)
            a.engine.sync()
            b.engine.sync()
            assertNotNull(b.db.articleDao().getArticle(id))

            // Device B is offline with a much higher local clock.
            b.db.syncDao().setClock(SyncClockEntity(account, 900L))
            b.repository.setRead(id, true)
            val staleEdit = b.repository.readPendingSync(account).single()
            assertEquals(901L, staleEdit.revision)

            // Device A's low-revision deletion is a permanent tombstone.
            a.repository.delete(id)
            val tombstone = a.repository.readPendingSync(account).single()
            assertEquals(2L, tombstone.revision)
            assertEquals("true", tombstone.fields["deleted"])

            a.engine.sync()
            b.engine.sync() // receives tombstone, then publishes its stale offline edit
            a.engine.sync() // rejects the higher-revision edit after deletion

            for (device in listOf(a, b)) {
                assertNull(device.db.articleDao().getArticle(id))
                val deleted = device.db.syncDao().states(account, id).single { it.field == "deleted" }
                assertEquals("true", deleted.valueJson.trim('"'))
                assertTrue(device.repository.readPendingSync(account).isEmpty())
            }
            assertTrue(drive.objects.values.any { it.first.startsWith("folio-v2-segment-") })
        } finally {
            a.db.close()
            b.db.close()
        }
    }

    @Test fun accountSwitchPreservesSeparatePendingOutboxesWithoutCrossDelivery() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val id = UUID.randomUUID().toString()
        val prefs = context.getSharedPreferences("account-switch-$id", Context.MODE_PRIVATE)
        val repository = ArticleRepository(context, db.articleDao(), emptyList(), database = db, syncPreferences = prefs)
        try {
            db.articleDao().upsertArticle(article(id))
            repository.beginSync("account-a")
            val a = repository.readPendingSync("account-a").single()
            repository.disconnectSync("account-a")
            repository.beginSync("account-b")
            val b = repository.readPendingSync("account-b").single()

            assertEquals("account-a", db.syncDao().pending("account-a").single().accountId)
            assertEquals("account-b", db.syncDao().pending("account-b").single().accountId)
            assertEquals(listOf(a), repository.readPendingSync("account-a"))
            assertEquals(listOf(b), repository.readPendingSync("account-b"))
            assertNotEquals(a.operationId, b.operationId)
            assertEquals("account-b", repository.currentSyncAccount())
        } finally {
            db.close()
        }
    }
}
