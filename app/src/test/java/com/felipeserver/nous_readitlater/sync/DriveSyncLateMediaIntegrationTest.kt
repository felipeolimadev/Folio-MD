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
class DriveSyncLateMediaIntegrationTest {
    @get:Rule val temporary = TemporaryFolder()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val account = "test-account"

    private class MemoryDrive : DriveSyncTransport {
        val objects = linkedMapOf<String, Pair<String, ByteArray>>()
        private var reserved = 0
        var failPackReads = false
        override suspend fun generateId() = "object-${++reserved}"
        override suspend fun create(id: String, name: String, mime: String, bytes: ByteArray) {
            if (id in objects) throw DriveApiException(409, "exists")
            objects[id] = name to bytes.copyOf()
        }
        override suspend fun get(id: String): ByteArray {
            val item = requireNotNull(objects[id])
            if (failPackReads && item.first.startsWith("folio-v2-pack-"))
                throw DriveApiException(503, "temporarily unavailable")
            return item.second.copyOf()
        }
        override suspend fun startCursor() = objects.size.toString()
        override suspend fun listFiles(page: String?) =
            DriveFilePage(objects.map { (id, item) -> DriveFileRef(id, item.first) }, null)
        override suspend fun findFile(name: String): DriveFileRef? =
            objects.entries.firstOrNull { it.value.first == name }?.let { DriveFileRef(it.key, name) }
        override suspend fun changes(cursor: String) = DriveChangePage(
            objects.entries.drop(cursor.toInt()).map { DriveChangeRef(it.key, it.value.first, false) },
            null, objects.size.toString())
    }

    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        return try { ByteArrayOutputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            it.toByteArray()
        } } finally { bitmap.recycle() }
    }

    @Test fun lateImageMovesBetweenIndependentLibrariesWithoutNewBodyOperation() = runBlocking {
        val a = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val b = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val id = UUID.randomUUID().toString()
        val ref = "../images/${UUID.randomUUID()}.png?width=640&amp;format=webp"
        val markdown = """
            # Saved
            > ![Image][hero]
            >
            > [hero]:
            >   <$ref>
            >   "Image title"

            <video poster="$ref"></video>
            <img src="/placeholder.gif" data-src="$ref" alt="Lazy image">
        """.trimIndent()
        val drive = MemoryDrive()
        val dirA = temporary.newFolder("device-a")
        val dirB = temporary.newFolder("device-b")
        val mediaA = SyncMediaStore(context, dirA)
        val mediaB = SyncMediaStore(context, dirB)
        fun prefs(name: String) = context.getSharedPreferences("$id-$name", Context.MODE_PRIVATE)
        val repoA = ArticleRepository(context, a.articleDao(), emptyList(), database = a,
            syncPreferences = prefs("account-a"), syncMediaStore = mediaA)
        val repoB = ArticleRepository(context, b.articleDao(), emptyList(), database = b,
            syncPreferences = prefs("account-b"), syncMediaStore = mediaB)
        fun engineA() = DriveSyncEngine(context, account, drive, repository = repoA,
            media = mediaA, state = prefs("drive-a"), root = File(dirA, "drive"))
        fun engineB() = DriveSyncEngine(context, account, drive, repository = repoB,
            media = mediaB, state = prefs("drive-b"), root = File(dirB, "drive"))
        try {
            a.articleDao().upsertArticle(ArticleEntity(id, "https://example.com/article", "Saved",
                null, null, "link", null, markdown, null, 1L))
            a.offlineMediaDao().insert(OfflineMediaJob(id, "partial", 1, 0))
            repoA.beginSync(account)
            repoB.beginSync(account)
            engineA().sync()
            engineB().sync()
            assertEquals(markdown, b.articleDao().getArticle(id)?.primaryMarkdown)
            assertNull(mediaB.resolveFile(id, ref))
            val clock = a.syncDao().clock(account)
            val originalBody = a.syncDao().states(account, id).single { it.field == "primaryMarkdown" }
            val segments = drive.objects.count { it.value.first.startsWith("folio-v2-segment-") }
            val image = png()
            mediaA.saveRestored(id, ref, "image/png", image)
            engineA().sync()
            assertEquals(1, drive.objects.count { it.value.first.startsWith(DriveLateMedia.PREFIX) })
            assertEquals(segments, drive.objects.count { it.value.first.startsWith("folio-v2-segment-") })
            assertEquals(originalBody, a.syncDao().states(account, id).single { it.field == "primaryMarkdown" })
            assertEquals(clock, a.syncDao().clock(account))
            drive.failPackReads = true
            assertTrue(runCatching { engineB().sync() }.isFailure)
            assertNull(mediaB.resolveFile(id, ref))
            assertEquals(markdown, b.articleDao().getArticle(id)?.primaryMarkdown)
            drive.failPackReads = false
            engineB().sync()
            assertArrayEquals(image, mediaB.resolveFile(id, ref)?.readBytes())
            val resolved = mediaB.resolveMarkdown(id, markdown)
            assertTrue(resolved.contains("![Image](file:"))
            assertTrue(resolved.contains("Image title"))
            assertTrue(resolved.contains("> [hero]:"))
            assertEquals(markdown, b.articleDao().getArticle(id)?.primaryMarkdown)
            assertTrue(repoB.readPendingSync(account).isEmpty())
            engineA().sync()
            engineB().sync()
            // A receipt is not proof that the file is still present. Simulate
            // local loss after successful sync, then restart the engine.
            assertTrue(requireNotNull(mediaB.resolveFile(id, ref)).delete())
            assertNull(mediaB.resolveFile(id, ref))
            engineB().sync()
            assertArrayEquals(image, mediaB.resolveFile(id, ref)?.readBytes())
            assertEquals(markdown, b.articleDao().getArticle(id)?.primaryMarkdown)
            assertTrue(repoB.readPendingSync(account).isEmpty())
            assertEquals(1, drive.objects.count { it.value.first.startsWith(DriveLateMedia.PREFIX) })
            assertEquals(segments, drive.objects.count { it.value.first.startsWith("folio-v2-segment-") })
        } finally { a.close(); b.close() }
    }

    @Test fun absoluteLateMediaRemainsReadableWhenArticleHasNoBaseUrl() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val id = UUID.randomUUID().toString()
        val ref = "https://example.com/${UUID.randomUUID()}.png"
        val markdown = "![Image]($ref)"
        val media = SyncMediaStore(context, temporary.newFolder("absolute-no-base"))
        val repo = ArticleRepository(context, db.articleDao(), emptyList(), database = db,
            syncPreferences = context.getSharedPreferences("$id-no-base", Context.MODE_PRIVATE),
            syncMediaStore = media)
        try {
            db.articleDao().upsertArticle(ArticleEntity(id, null, "Saved",
                null, null, "link", null, markdown, null, 1L))
            repo.beginSync(account)
            val change = repo.readPendingSync(account).single()
            val image = SyncLocalImage(ref, "image/png", png())
            assertTrue(media.saveCaptured(id, image))
            val entry = lateMediaEntry(account, id, change.revision, change.operationId, image)

            assertArrayEquals(image.bytes, repo.readCurrentLateMedia(entry)?.bytes)
        } finally { db.close() }
    }

    @Test fun legacyPackUploadsAndRestoresRelativeImageUsingSavedArticleUrl() = runBlocking {
        val a = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val b = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val id = UUID.randomUUID().toString()
        val ref = "../images/${UUID.randomUUID()}.png?width=640&amp;format=webp"
        val lazyRef = "../images/" + UUID.randomUUID() + "-lazy.png?variant=full"
        val sourceSetOne = "../images/" + UUID.randomUUID() + "-source-1.webp?width=640&amp;format=webp"
        val sourceSetTwo = "../images/" + UUID.randomUUID() + "-source-2.webp"
        val imageSetOne = "../images/" + UUID.randomUUID() + "-image-1.png"
        val imageSetTwo = "../images/" + UUID.randomUUID() + "-image-2.png"
        val url = "https://example.com/articles/saved"
        val markdown = """
            <picture>
              <source srcset="$ref 1x">
              <source data-srcset="$sourceSetOne 1x, $sourceSetTwo 2x" sizes="100vw" type="image/webp">
              <img src="/placeholder.png" srcset="/placeholder-1.png 1x, /placeholder-2.png 2x"
                   data-srcset="$imageSetOne 1x, $imageSetTwo 2x" sizes="100vw" alt="Saved image">
            </picture>
            <video poster="$ref"></video>
            <img src="/placeholder.gif" data-src="$lazyRef" alt="Lazy image">
        """.trimIndent()
        val drive = MemoryDrive()
        val dirA = temporary.newFolder("relative-a")
        val dirB = temporary.newFolder("relative-b")
        val mediaA = SyncMediaStore(context, dirA)
        val mediaB = SyncMediaStore(context, dirB)
        fun prefs(name: String) = context.getSharedPreferences("$id-$name", Context.MODE_PRIVATE)
        val repoA = ArticleRepository(context, a.articleDao(), emptyList(), database = a,
            syncPreferences = prefs("account-a"), syncMediaStore = mediaA)
        val repoB = ArticleRepository(context, b.articleDao(), emptyList(), database = b,
            syncPreferences = prefs("account-b"), syncMediaStore = mediaB)
        fun engineA() = DriveSyncEngine(context, account, drive, repository = repoA,
            media = mediaA, state = prefs("drive-a"), root = File(dirA, "drive"))
        fun engineB() = DriveSyncEngine(context, account, drive, repository = repoB,
            media = mediaB, state = prefs("drive-b"), root = File(dirB, "drive"))
        try {
            a.articleDao().upsertArticle(ArticleEntity(id, url, "Saved",
                null, null, "link", null, markdown, null, 1L))
            val image = png()
            val lazyImage = png()
            val sourceImageOne = png()
            val sourceImageTwo = png()
            val imageSetOneBytes = png()
            val imageSetTwoBytes = png()
            mediaA.saveRestored(id, ref, "image/png", image)
            mediaA.saveRestored(id, lazyRef, "image/png", lazyImage)
            mediaA.saveRestored(id, sourceSetOne, "image/png", sourceImageOne)
            mediaA.saveRestored(id, sourceSetTwo, "image/png", sourceImageTwo)
            mediaA.saveRestored(id, imageSetOne, "image/png", imageSetOneBytes)
            mediaA.saveRestored(id, imageSetTwo, "image/png", imageSetTwoBytes)
            assertNotNull(mediaA.resolveFile(id, ref))
            assertNotNull(mediaA.resolveFile(id, lazyRef))
            repoA.beginSync(account)
            repoB.beginSync(account)

            engineA().sync()
            engineB().sync()

            assertEquals(markdown, b.articleDao().getArticle(id)?.primaryMarkdown)
            assertArrayEquals(image, mediaB.resolveFile(id, ref)?.readBytes())
            assertArrayEquals(lazyImage, mediaB.resolveFile(id, lazyRef)?.readBytes())
            assertArrayEquals(sourceImageOne, mediaB.resolveFile(id, sourceSetOne)?.readBytes())
            assertArrayEquals(sourceImageTwo, mediaB.resolveFile(id, sourceSetTwo)?.readBytes())
            assertArrayEquals(imageSetOneBytes, mediaB.resolveFile(id, imageSetOne)?.readBytes())
            assertArrayEquals(imageSetTwoBytes, mediaB.resolveFile(id, imageSetTwo)?.readBytes())
            val rendered = mediaB.resolveMarkdown(id, b.articleDao().getArticle(id)!!.primaryMarkdown)
            assertEquals(7, Regex("file:").findAll(rendered).count())
            assertTrue(rendered.contains("data-src=" + '"' + lazyRef + '"'))
            assertTrue(rendered.contains("<source srcset=" + '"' + "file:"))
            assertFalse(rendered.contains("<source data-srcset="))
            assertTrue(rendered.contains("data-srcset=" + '"' + "$imageSetOne 1x, $imageSetTwo 2x" + '"'))
            assertTrue(rendered.contains("sizes=" + '"' + "100vw" + '"'))
            assertTrue(rendered.contains("type=" + '"' + "image/webp" + '"'))
            assertTrue(rendered.contains("src=" + '"' + "/placeholder.png" + '"'))
            assertFalse(rendered.contains("placeholder.gif"))
            assertTrue(repoB.readPendingSync(account).isEmpty())
            assertTrue(drive.objects.values.none { it.first.startsWith(DriveLateMedia.PREFIX) })
        } finally { a.close(); b.close() }
    }

    @Test fun legacyPackRepairsMissingRasterWithoutPublishingNewTextOrMediaDescriptor() = runBlocking {
        val a = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val b = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val id = UUID.randomUUID().toString()
        val ref = "https://example.com/${UUID.randomUUID()}.png"
        val markdown = "![Saved image]($ref)"
        val drive = MemoryDrive()
        val dirA = temporary.newFolder("legacy-a")
        val dirB = temporary.newFolder("legacy-b")
        val mediaA = SyncMediaStore(context, dirA)
        val mediaB = SyncMediaStore(context, dirB)
        fun prefs(name: String) = context.getSharedPreferences("$id-$name", Context.MODE_PRIVATE)
        val repoA = ArticleRepository(context, a.articleDao(), emptyList(), database = a,
            syncPreferences = prefs("account-a"), syncMediaStore = mediaA)
        val repoB = ArticleRepository(context, b.articleDao(), emptyList(), database = b,
            syncPreferences = prefs("account-b"), syncMediaStore = mediaB)
        fun engineA() = DriveSyncEngine(context, account, drive, repository = repoA,
            media = mediaA, state = prefs("drive-a"), root = File(dirA, "drive"))
        fun engineB() = DriveSyncEngine(context, account, drive, repository = repoB,
            media = mediaB, state = prefs("drive-b"), root = File(dirB, "drive"))
        try {
            a.articleDao().upsertArticle(ArticleEntity(id, "https://example.com/article", "Saved",
                null, null, "link", null, markdown, null, 1L))
            // Legacy save: media exists before the original text sync and
            // there is no offline-media job or independent descriptor.
            val image = png()
            mediaA.saveRestored(id, ref, "image/png", image)
            repoA.beginSync(account)
            repoB.beginSync(account)
            engineA().sync()
            // The initial restore must commit text and retain its media journal
            // even when the original pack is unavailable.
            drive.failPackReads = true
            engineB().sync()
            assertEquals(markdown, b.articleDao().getArticle(id)?.primaryMarkdown)
            assertNull(mediaB.resolveFile(id, ref))
            assertTrue(File(dirB, "drive/media").listFiles().orEmpty().any { it.extension == "gz" })
            val initialRetryKey = prefs("drive-b").all.keys.single { it.startsWith("legacy_media_retry:") }
            drive.failPackReads = false
            engineB().sync()
            assertNull(mediaB.resolveFile(id, ref))
            assertTrue(prefs("drive-b").edit().putLong(initialRetryKey, 1L).commit())
            engineB().sync()
            assertArrayEquals(image, mediaB.resolveFile(id, ref)?.readBytes())
            assertTrue(File(dirB, "drive/media").listFiles().orEmpty().none { it.extension == "gz" })
            val originalBody = b.syncDao().states(account, id).single { it.field == "primaryMarkdown" }
            val objectCount = drive.objects.size
            assertTrue(drive.objects.values.none { it.first.startsWith(DriveLateMedia.PREFIX) })
            assertTrue(requireNotNull(mediaB.resolveFile(id, ref)).delete())
            assertNull(mediaB.resolveFile(id, ref))
            // Legacy repair failures cannot mark text sync as failed.
            drive.failPackReads = true
            engineB().sync()
            assertNull(mediaB.resolveFile(id, ref))
            assertEquals(markdown, b.articleDao().getArticle(id)?.primaryMarkdown)
            val retryKey = prefs("drive-b").all.keys.single { it.startsWith("legacy_media_retry:") }
            assertTrue(prefs("drive-b").getLong(retryKey, 0L) > System.currentTimeMillis())
            // A new engine respects the durable delay.
            drive.failPackReads = false
            engineB().sync()
            assertNull(mediaB.resolveFile(id, ref))
            // Simulate expiry of the persisted backoff.
            assertTrue(prefs("drive-b").edit().putLong(retryKey, 1L).commit())
            engineB().sync()
            assertArrayEquals(image, mediaB.resolveFile(id, ref)?.readBytes())
            assertEquals(originalBody, b.syncDao().states(account, id).single { it.field == "primaryMarkdown" })
            assertTrue(repoB.readPendingSync(account).isEmpty())
            assertEquals(objectCount, drive.objects.size)
            assertFalse(prefs("drive-b").contains(retryKey))
        } finally { a.close(); b.close() }
    }

}
