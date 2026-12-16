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
import java.io.File
import java.nio.file.Files
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SyncMediaCleanupTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val ref = "https://example.com/image.png"
    private fun article(id: String) = ArticleEntity(id, "https://example.com/a", "Title",
        null, null, "link", null, "![x]($ref)", null, 0L)
    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
                stream.toByteArray()
            }
        } finally { bitmap.recycle() }
    }

    @Test fun cleanupPreservesLiveRecentAndUnknownDirectories() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val store = SyncMediaStore(context)
        val now = System.currentTimeMillis()
        val old = now - SyncMediaStore.ORPHAN_GRACE_MILLIS - 60000L
        val ids = List(4) { UUID.randomUUID().toString() }
        val bytes = png()
        try {
            val dirs = ids.map { id ->
                store.saveRestored(id, ref, "image/png", bytes)
                requireNotNull(store.resolveFile(id, ref)).parentFile!!
            }
            db.articleDao().upsertArticle(article(ids[0]))
            // The live and orphan files are both old; only the absent article is eligible.
            for (i in listOf(0, 1, 3)) {
                dirs[i].listFiles()!!.forEach { assertTrue(it.setLastModified(old)) }
                assertTrue(dirs[i].setLastModified(old))
            }
            val unexpected = File(dirs[3], "unknown")
            unexpected.writeText("preserve")
            assertTrue(unexpected.setLastModified(old))
            assertTrue(dirs[3].setLastModified(old))
            assertEquals(1, cleanupOfflineMedia(db, store))
            assertArrayEquals(bytes, store.resolveFile(ids[0], ref)?.readBytes())
            assertFalse(dirs[1].exists())
            assertTrue(dirs[2].exists())
            assertTrue(unexpected.exists())
            assertEquals(0, cleanupOfflineMedia(db, store))
        } finally { db.close() }
    }

    @Test fun cleanupNeverFollowsSymlinks() = runBlocking {
        val store = SyncMediaStore(context)
        val id = UUID.randomUUID().toString()
        val bytes = png()
        store.saveRestored(id, ref, "image/png", bytes)
        val dir = requireNotNull(store.resolveFile(id, ref)).parentFile!!
        val outside = File(context.filesDir, "outside-${UUID.randomUUID()}")
        outside.writeText("keep")
        val link = File(dir, "a".repeat(64))
        Files.createSymbolicLink(link.toPath(), outside.toPath())
        val old = System.currentTimeMillis() - SyncMediaStore.ORPHAN_GRACE_MILLIS - 60000L
        dir.listFiles()!!.filter { it != link }.forEach { assertTrue(it.setLastModified(old)) }
        assertTrue(dir.setLastModified(old))
        assertEquals(0, store.cleanupOrphans(emptyList()))
        assertTrue(dir.exists())
        assertEquals("keep", outside.readText())
    }

    @Test fun deletionDuringDownloadCannotRecreateMedia() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val store = SyncMediaStore(context)
        val id = UUID.randomUUID().toString()
        try {
            db.articleDao().upsertArticle(article(id))
            db.offlineMediaDao().insert(OfflineMediaJob(id))
            val bytes = png()
            val capture = OfflineImageCapture(store) { url, _ ->
                db.articleDao().deleteArticle(id)
                SyncLocalImage(url, "image/png", bytes)
            }
            assertFalse(OfflineMediaProcessor(db, capture).run(id, 0))
            assertNull(store.resolveFile(id, ref))
            assertNull(db.offlineMediaDao().get(id))
        } finally { db.close() }
    }

    @Test fun changedMarkdownDoesNotCommitStaleDownloadOrCounts() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val store = SyncMediaStore(context)
        val id = UUID.randomUUID().toString()
        try {
            db.articleDao().upsertArticle(article(id))
            db.offlineMediaDao().insert(OfflineMediaJob(id))
            val bytes = png()
            val capture = OfflineImageCapture(store) { url, _ ->
                db.articleDao().upsertArticle(article(id).copy(primaryMarkdown = "New text"))
                SyncLocalImage(url, "image/png", bytes)
            }
            assertTrue(OfflineMediaProcessor(db, capture).run(id, 0))
            assertNull(store.resolveFile(id, ref))
            assertEquals(OfflineMediaJob(id), db.offlineMediaDao().get(id))
            assertFalse(OfflineMediaProcessor(db, capture).run(id, 1))
            assertEquals("eligible_done", db.offlineMediaDao().get(id)?.status)
        } finally { db.close() }
    }
}
