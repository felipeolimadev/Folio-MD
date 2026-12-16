package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DriveMediaRestoreTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val ref = "https://example.com/image.png"
    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
                stream.toByteArray()
            }
        } finally { bitmap.recycle() }
    }

    @Test fun restoreRejectsStaleBodyTombstoneAndDisconnectedAccountWithoutChangingSyncRevision() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val repository = ArticleRepository(context, db.articleDao(), emptyList(), database = db,
            syncPreferences = context.getSharedPreferences("restore-test-${UUID.randomUUID()}", Context.MODE_PRIVATE))
        val id = UUID.randomUUID().toString()
        val account = "test-account"
        val markdown = "![x]($ref)"
        val store = SyncMediaStore(context)
        try {
            db.articleDao().upsertArticle(ArticleEntity(id, "https://example.com/a", "Title",
                null, null, "link", null, markdown, null, 1L))
            repository.beginSync(account)
            val change = repository.readPendingSync(account).single { it.fields.containsKey("primaryMarkdown") }
            val image = png()
            val pack = DriveV2Codec.mediaPack(listOf(SyncLocalImage(ref, "image/png", image)))
            val descriptor = DriveLateMedia(id, change.revision, change.operationId, ref, "image/png",
                DriveV2Codec.hash(image), "pack-id", DriveV2Codec.hash(pack))
            val before = db.syncDao().clock(account)
            assertArrayEquals(image, descriptor.verifyImage(pack))
            assertFalse(repository.restoreLateSyncImage(account, descriptor.copy(reference = "https://example.com/not-in-body.png"), image))
            assertTrue(repository.restoreLateSyncImage(account, descriptor, image))
            assertEquals(before, db.syncDao().clock(account))
            assertArrayEquals(image, store.resolveFile(id, ref)?.readBytes())
            assertFalse(repository.restoreLateSyncImage("other-account", descriptor, image))
            repository.applyRemoteSync(account, listOf(SyncChange(id, "new-body", change.revision + 1,
                mapOf("primaryMarkdown" to "new body"))))
            assertFalse(repository.restoreLateSyncImage(account, descriptor, image))
            val newStamp = descriptor.copy(bodyRevision = change.revision + 1, bodyOperationId = "new-body")
            assertFalse(repository.restoreLateSyncImage(account, newStamp, image))
            repository.applyRemoteSync(account, listOf(SyncChange(id, "deleted", change.revision + 2,
                mapOf("deleted" to "true"))))
            assertFalse(repository.restoreCurrentSyncImage(account, id, change.revision + 1, "new-body",
                ref, "image/png", image))
            assertNull(db.articleDao().getArticle(id))
            repository.disconnectSync(account)
            assertFalse(repository.restoreLateSyncImage(account, descriptor, image))
        } finally { db.close() }
    }
}
