package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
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
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SyncMediaStoreRasterOnlyTest {
    @get:Rule val temporary = TemporaryFolder()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }
        } finally { bitmap.recycle() }
    }

    @Test fun rawSvgFromDataAndFileSourcesNeverEntersMediaPack() = runBlocking {
        val store = SyncMediaStore(context, temporary.newFolder("store"))
        val articleId = UUID.randomUUID().toString()
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10"><rect width="10" height="10"/></svg>"""
            .toByteArray()
        val svgFile = temporary.newFile("source.svg").apply { writeBytes(svg) }
        val fileReference = Uri.fromFile(svgFile).toString()
        val dataReference = "data:image/svg+xml;base64," + Base64.encodeToString(svg, Base64.NO_WRAP)
        val markdown = "![file]($fileReference) ![data]($dataReference)"

        assertEquals(
            listOf(fileReference, dataReference),
            MarkdownMediaReferences.inline(markdown).map { it.reference },
        )
        assertTrue(store.localImages(articleId, markdown).isEmpty())
        assertFalse(store.saveCaptured(articleId, SyncLocalImage(fileReference, "image/svg+xml", svg)))
        assertFalse(store.saveCaptured(articleId, SyncLocalImage(fileReference, "image/png", svg)))
        store.saveRestored(articleId, fileReference, "image/svg+xml", svg)
        store.saveRestored(articleId, "https://example.com/spoof.png", "image/png", svg)
        assertNull(store.resolveFile(articleId, fileReference))
        assertNull(store.resolveFile(articleId, "https://example.com/spoof.png"))
    }

    private fun jpeg(): ByteArray {
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
                output.toByteArray()
            }
        } finally { bitmap.recycle() }
    }

    @Test fun coverPreviewMustBeARealJpegBeforeSyncExport() = runBlocking {
        val storageDirectory = temporary.newFolder("cover-root")
        val store = SyncMediaStore(context, storageDirectory)
        val articleId = UUID.randomUUID().toString()
        val previewDirectory = java.io.File(storageDirectory, "article-previews").apply { mkdirs() }
        val preview = java.io.File(previewDirectory, "$articleId.jpg")
        try {
            preview.writeText("""<svg xmlns="http://www.w3.org/2000/svg"><rect width="4" height="4"/></svg>""")
            assertTrue(store.localImages(articleId, "").isEmpty())

            preview.writeBytes(png())
            assertTrue(store.localImages(articleId, "").isEmpty())

            preview.writeBytes(jpeg())
            val cover = store.localImages(articleId, "").single()
            assertEquals(SyncMediaStore.COVER_REF, cover.originalRef)
            assertEquals("image/jpeg", cover.mimeType)
        } finally {
            preview.delete()
        }
    }

    @Test fun rasterMediaStillRestoresAndIsReturnedForSync() = runBlocking {
        val store = SyncMediaStore(context, temporary.newFolder("raster-store"))
        val articleId = UUID.randomUUID().toString()
        val reference = "https://example.com/photo.png"
        val bytes = png()

        store.saveRestored(articleId, reference, "image/png", bytes)

        val image = store.localImages(articleId, "![photo]($reference)").single()
        assertEquals(reference, image.originalRef)
        assertEquals("image/png", image.mimeType)
        assertArrayEquals(bytes, image.bytes)
    }
}
