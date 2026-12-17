package com.felipeserver.nous_readitlater.data

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.felipeserver.nous_readitlater.sync.SyncLocalImage
import kotlinx.coroutines.CancellationException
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
class ArticlePreviewStoreTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun png(width: Int = 1024, height: Int = 768): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun html(image: String) =
        """<meta property="og:image" content="$image">"""

    @Test fun downloadsThroughInjectedBoundedFetcherAndPersistsOnlyDownsampledJpeg() = runBlocking {
        val articleId = UUID.randomUUID().toString()
        val calls = mutableListOf<Pair<String, Int>>()
        val store = ArticlePreviewStore(temporary.newFolder("preview")) { url, limit ->
            calls += Pair(url, limit)
            SyncLocalImage(url, "image/png", png())
        }

        val file = requireNotNull(
            store.save(articleId, html("../assets/cover.png"), "https://example.com/articles/story"),
        )

        assertEquals(listOf("https://example.com/assets/cover.png" to (4 * 1024 * 1024)), calls)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        assertEquals("image/jpeg", bounds.outMimeType)
        assertTrue(bounds.outWidth in 1..512)
        assertTrue(bounds.outHeight in 1..512)
        assertTrue(file.length() in 1..(512 * 1024).toLong())
        assertEquals(file, store.fileFor(articleId))
    }

    @Test fun htmlAttributeEntitiesAreDecodedExactlyOnce() = runBlocking {
        val expectedNetworkUrl = "https://example.com/cover.png?x=1&amp;y=2"
        val store = ArticlePreviewStore(temporary.newFolder("entity-decode")) { url, _ ->
            assertEquals(expectedNetworkUrl, url)
            SyncLocalImage(url, "image/png", png(8, 8))
        }

        assertNotNull(
            store.save(
                UUID.randomUUID().toString(),
                html("https://example.com/cover.png?x=1&amp;amp;y=2"),
                "https://example.com/story",
            ),
        )
    }

    @Test fun imgSrcAttributeEntitiesAreDecodedExactlyOnce() = runBlocking {
        val expectedNetworkUrl = "https://example.com/cover.png?x=1&amp;y=2"
        val store = ArticlePreviewStore(temporary.newFolder("img-entity-decode")) { url, _ ->
            assertEquals(expectedNetworkUrl, url)
            SyncLocalImage(url, "image/png", png(8, 8))
        }

        assertNotNull(
            store.save(
                UUID.randomUUID().toString(),
                """<img src="https://example.com/cover.png?x=1&amp;amp;y=2">""",
                "https://example.com/story",
            ),
        )
    }

    @Test fun rejectsHttpAlternatePortAndCredentialedImageUrlsBeforeFetching() = runBlocking {
        val invalid = listOf(
            "http://example.com/cover.png",
            "https://example.com:8443/cover.png",
            "https://user:pass@example.com/cover.png",
        )
        invalid.forEachIndexed { index, imageUrl ->
            var calls = 0
            val store = ArticlePreviewStore(temporary.newFolder("invalid-$index")) { url, _ ->
                calls++
                SyncLocalImage(url, "image/png", png(8, 8))
            }

            assertNull(store.save(UUID.randomUUID().toString(), html(imageUrl), "https://example.com/story"))
            assertEquals(0, calls)
        }
    }

    @Test fun defaultFetcherRejectsPrivateIpLiteralBeforeConnecting() = runBlocking {
        val store = ArticlePreviewStore(temporary.newFolder("private-ip"))

        assertNull(
            store.save(
                UUID.randomUUID().toString(),
                html("https://127.0.0.1/cover.png"),
                "https://example.com/story",
            ),
        )
    }

    @Test fun rejectsMismatchedMimeAndMalformedRasterBytes() = runBlocking {
        val url = "https://example.com/cover.png"
        val mismatched = ArticlePreviewStore(temporary.newFolder("mime-mismatch")) { reference, _ ->
            SyncLocalImage(reference, "image/jpeg", png(8, 8))
        }
        assertNull(mismatched.save(UUID.randomUUID().toString(), html(url), "https://example.com/story"))

        val malformed = ArticlePreviewStore(temporary.newFolder("malformed")) { reference, _ ->
            SyncLocalImage(reference, "image/png", "not a PNG".encodeToByteArray())
        }
        assertNull(malformed.save(UUID.randomUUID().toString(), html(url), "https://example.com/story"))
    }

    @Test fun cancellationFromSafeFetcherPropagatesAndClearsRetryMarker() = runBlocking {
        val directory = temporary.newFolder("cancelled")
        val articleId = UUID.randomUUID().toString()
        val store = ArticlePreviewStore(directory) { _, _ ->
            throw CancellationException("preview cancelled")
        }
        try {
            store.save(articleId, html("https://example.com/cover.png"), "https://example.com/story")
            fail("Expected cancellation to propagate")
        } catch (cancelled: CancellationException) {
            assertEquals("preview cancelled", cancelled.message)
        }
        assertFalse(File(directory, "$articleId.checked").exists())

        var retryCalls = 0
        val retry = ArticlePreviewStore(directory) { url, _ ->
            retryCalls++
            SyncLocalImage(url, "image/png", png(8, 8))
        }
        assertNotNull(
            retry.save(
                articleId,
                html("https://example.com/cover.png"),
                "https://example.com/story",
            ),
        )
        assertEquals(1, retryCalls)
    }
}
