package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DriveSyncRecoveryIntegrationTest {
    @get:Rule val temporary = TemporaryFolder()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val account = "recovery-google-subject"

    private class MemoryDrive : DriveSyncTransport {
        val objects = linkedMapOf<String, Pair<String, ByteArray>>()
        private var reserved = 0
        var failSegmentCreateOnce = false
        var failSegmentReadOnce = false

        override suspend fun generateId() = "object-${++reserved}"

        override suspend fun create(id: String, name: String, mime: String, bytes: ByteArray) {
            if (failSegmentCreateOnce && name.startsWith("folio-v2-segment-")) {
                failSegmentCreateOnce = false
                throw DriveApiException(503, "simulated segment upload interruption")
            }
            if (id in objects) throw DriveApiException(409, "exists")
            objects[id] = name to bytes.copyOf()
        }

        override suspend fun get(id: String): ByteArray {
            val item = requireNotNull(objects[id])
            if (failSegmentReadOnce && item.first.startsWith("folio-v2-segment-")) {
                failSegmentReadOnce = false
                throw DriveApiException(503, "simulated segment download interruption")
            }
            return item.second.copyOf()
        }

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

    private data class Device(
        val db: ArticleDatabase,
        val repository: ArticleRepository,
        val media: SyncMediaStore,
        val engine: () -> DriveSyncEngine,
    )

    private fun device(name: String, drive: MemoryDrive): Device {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val directory = temporary.newFolder(name)
        fun prefs(suffix: String) = context.getSharedPreferences("$name-$suffix", Context.MODE_PRIVATE)
        val media = SyncMediaStore(context, directory)
        val repository = ArticleRepository(
            context, db.articleDao(), emptyList(), database = db,
            syncPreferences = prefs("binding"), syncMediaStore = media,
        )
        val engine = {
            DriveSyncEngine(
                context, account, drive, repository = repository, media = media,
                state = prefs("engine"), root = File(directory, "drive"),
            )
        }
        return Device(db, repository, media, engine)
    }

    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                it.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun restartResumesUploadJournalAfterPackSucceedsButSegmentFails() = runBlocking {
        val drive = MemoryDrive().apply { failSegmentCreateOnce = true }
        val device = device("upload-restart", drive)
        val id = UUID.randomUUID().toString()
        val reference = "https://example.com/${UUID.randomUUID()}.png"
        val markdown = "![Photo]($reference)"
        val image = png()
        try {
            device.db.articleDao().upsertArticle(ArticleEntity(
                id, "https://example.com/article", "Saved", null, null,
                "link", null, markdown, null, 1L,
            ))
            device.media.saveRestored(id, reference, "image/png", image)
            device.repository.beginSync(account)

            assertTrue(runCatching { device.engine().sync() }.exceptionOrNull() is DriveApiException)
            assertTrue(device.repository.readPendingSync(account).isNotEmpty())
            assertEquals(1, drive.objects.values.count { it.first.startsWith("folio-v2-pack-") })
            assertEquals(0, drive.objects.values.count { it.first.startsWith("folio-v2-segment-") })
            assertTrue(File(temporary.root, "upload-restart/drive/outgoing/manifest.json").isFile)

            // A new engine instance simulates process death/recreation with the same journal.
            device.engine().sync()
            assertTrue(device.repository.readPendingSync(account).isEmpty())
            assertEquals(1, drive.objects.values.count { it.first.startsWith("folio-v2-pack-") })
            assertEquals(1, drive.objects.values.count { it.first.startsWith("folio-v2-segment-") })
            assertFalse(File(temporary.root, "upload-restart/drive/outgoing").exists())
            assertFalse(File(temporary.root, "upload-restart/drive/outgoing-complete").exists())
        } finally {
            device.db.close()
        }
    }

    @Test fun restartRetriesFailedSegmentDownloadWithoutAdvancingCursorOrPartiallyApplying() = runBlocking {
        val drive = MemoryDrive()
        val source = device("download-source", drive)
        val target = device("download-target", drive)
        val id = UUID.randomUUID().toString()
        try {
            source.db.articleDao().upsertArticle(ArticleEntity(
                id, "https://example.com/article", "Recoverable title", null, null,
                "link", null, "# Recoverable body", null, 1L,
            ))
            source.repository.beginSync(account)
            source.engine().sync()

            target.repository.beginSync(account)
            drive.failSegmentReadOnce = true
            assertTrue(runCatching { target.engine().sync() }.exceptionOrNull() is DriveApiException)
            assertNull(target.db.articleDao().getArticle(id))
            assertTrue(target.db.syncDao().states(account, id).isEmpty())
            assertFalse(context.getSharedPreferences("download-target-engine", Context.MODE_PRIVATE).contains("cursor"))

            // The same durable account state is reopened; the uncommitted page is fetched again.
            target.engine().sync()
            assertEquals("Recoverable title", target.db.articleDao().getArticle(id)?.title)
            assertEquals("# Recoverable body", target.db.articleDao().getArticle(id)?.primaryMarkdown)
            assertTrue(target.repository.readPendingSync(account).isEmpty())
            assertTrue(context.getSharedPreferences("download-target-engine", Context.MODE_PRIVATE).contains("cursor"))
        } finally {
            source.db.close()
            target.db.close()
        }
    }
}
