package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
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
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OfflineSvgCaptureTest {
    @get:Rule val temporary = TemporaryFolder()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun svg(): ByteArray = """
        <svg xmlns="http://www.w3.org/2000/svg" width="120" height="60" viewBox="0 0 120 60">
            <defs><linearGradient id="paint"><stop offset="0%" stop-color="#ff0000"/><stop offset="100%" stop-color="#0000ff"/></linearGradient></defs>
            <rect width="120" height="60" fill="url(#paint)"/>
        </svg>
    """.trimIndent().toByteArray()

    @Test fun fetchedSvgBecomesPngAndKeepsRawMarkdownReferenceForV2Sync() = runBlocking {
        val articleId = UUID.randomUUID().toString()
        val baseUrl = "https://example.com/articles/story"
        val rawReference = "../assets/diagram.svg"
        val fetchUrl = "https://example.com/assets/diagram.svg"
        val markdown = "![Diagram]($rawReference)"
        val store = SyncMediaStore(context, temporary.newFolder("media"))
        val source = svg()
        val calls = mutableListOf<String>()
        val capture = OfflineImageCapture(store) { url, limit ->
            calls += url
            val decoded = OfflineImageFetcher.decodeFetchedMedia(url, "image/svg+xml", source)
            assertNotNull(decoded)
            assertTrue(requireNotNull(decoded).bytes.size <= limit)
            decoded
        }

        assertEquals(OfflineImageReport(1, 1, 1), capture.prepare(articleId, markdown, baseUrl = baseUrl))
        assertEquals(listOf(fetchUrl), calls)

        val image = store.localImages(articleId, markdown, baseUrl).single()
        assertEquals(rawReference, image.originalRef)
        assertEquals("image/png", image.mimeType)
        assertEquals("image/png", OfflineImagePolicy.rasterMime(image.bytes))
        assertNotNull(store.resolveFile(articleId, rawReference))
        assertNull(store.resolveFile(articleId, fetchUrl))

        val rendered = store.resolveMarkdown(articleId, markdown)
        assertTrue(rendered.contains("![Diagram](file:"))
        assertFalse(rendered.contains(rawReference))

        val imageHash = DriveV2Codec.hash(image.bytes)
        val packBytes = ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry(imageHash))
                zip.write(image.bytes)
                zip.closeEntry()
            }
            output.toByteArray()
        }
        val descriptor = DriveLateMedia(
            articleId = articleId,
            bodyRevision = 1L,
            bodyOperationId = "body-operation",
            reference = rawReference,
            mime = image.mimeType,
            imageHash = imageHash,
            packId = "pack-id",
            packHash = DriveV2Codec.hash(packBytes),
        )
        assertArrayEquals(image.bytes, descriptor.verifyImage(packBytes))
        assertTrue(runCatching { descriptor.copy(mime = "image/svg+xml") }.isFailure)
    }

    @Test fun invalidOrOversizedSvgIsNotPromotedToOfflineMedia() = runBlocking {
        val articleId = UUID.randomUUID().toString()
        val reference = "https://example.com/assets/unsafe.svg"
        val markdown = "![Unsafe]($reference)"
        val store = SyncMediaStore(context, temporary.newFolder("unsafe-media"))
        val malicious = """
            <svg xmlns="http://www.w3.org/2000/svg">
                <script>fetch('https://evil.example/')</script>
            </svg>
        """.trimIndent().toByteArray()
        val capture = OfflineImageCapture(store) { url, _ ->
            OfflineImageFetcher.decodeFetchedMedia(url, "image/svg+xml", malicious)
        }

        assertEquals(OfflineImageReport(1, 0, 0), capture.prepare(articleId, markdown))
        assertNull(store.resolveFile(articleId, reference))
        assertEquals(markdown, store.resolveMarkdown(articleId, markdown))
        assertNull(OfflineImageFetcher.decodeFetchedMedia(reference, "image/svg+xml",
            ByteArray(SvgRasterizer.MAX_SOURCE_BYTES + 1)))
        assertNull(OfflineImageFetcher.decodeFetchedMedia(reference, "image/svg+xml", pngBytes()))
    }

    private fun pngBytes(): ByteArray {
        val bitmap = android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use { output ->
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }
}
