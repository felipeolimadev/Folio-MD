package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.UnknownHostException
import okhttp3.Dns
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OfflineImageCaptureTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
                stream.toByteArray()
            }
        } finally { bitmap.recycle() }
    }

    @Test fun discoveryOnlyIncludesSupportedInlineImageReferences() {
        val raw = """
            ![one](https://example.com/one.png)
            ![duplicate](https://example.com/one.png)
            ![two](<https://example.com/two.png>)
            [normal link](https://example.com/link)
            ![insecure](http://example.com/insecure.png)
            ![local](file:///data/secret)
            ![credentials](https://user:pass@example.com/secret.png)
            ![relative](relative.png)
            `![code](https://example.com/code.png)`
        """.trimIndent()
        assertEquals(listOf("https://example.com/one.png", "https://example.com/two.png"),
            OfflineImagePolicy.references(raw))
        assertFalse(OfflineImagePolicy.eligibleUrl("https://example.com:8443/image"))
    }

    @Test fun discoverySupportsCommonInlineImageTitleDelimiters() {
        val markdown = """
            ![double](https://example.com/double.png "Double quoted title")
            ![single](https://example.com/single.png 'Single quoted title')
            ![parenthesized](https://example.com/paren.png (Parenthesized title))
            ![angle](<https://example.com/angle.png> "Angle destination title")
            ![unquoted](https://example.com/not-supported.png unquoted title)
        """.trimIndent()

        assertEquals(
            listOf(
                "https://example.com/double.png",
                "https://example.com/single.png",
                "https://example.com/paren.png",
                "https://example.com/angle.png",
            ),
            OfflineImagePolicy.references(markdown),
        )
    }

    @Test fun addressPolicyRejectsLocalAndSpecialNetworks() {
        for (host in listOf("127.0.0.1", "10.0.0.1", "192.168.1.2", "172.16.1.2",
            "169.254.169.254", "100.64.0.1", "0.0.0.0", "::1", "fc00::1", "fe80::1",
            "::ffff:127.0.0.1", "2001:db8::1", "203.0.113.1")) {
            assertFalse(host, OfflineImagePolicy.publicAddress(InetAddress.getByName(host)))
        }
        assertTrue(OfflineImagePolicy.publicAddress(InetAddress.getByName("8.8.8.8")))
        assertTrue(OfflineImagePolicy.publicAddress(InetAddress.getByName("2606:4700:4700::1111")))
    }

    @Test fun dnsRejectsMixedAnswersAndDoesNotDiscardPublicAddressesByPrefix() {
        val public = InetAddress.getByName("192.30.252.1")
        val local = InetAddress.getByName("192.168.1.1")
        assertTrue(OfflineImagePolicy.publicAddress(public))
        assertFalse(OfflineImagePolicy.publicAddress(InetAddress.getByName("192.0.2.1")))
        fun resolver(vararg addresses: InetAddress) = PublicMediaDns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = addresses.toList()
        })
        assertEquals(listOf(public), resolver(public).lookup("example.com"))
        assertTrue(runCatching { resolver(public, local).lookup("example.com") }.exceptionOrNull() is UnknownHostException)
        assertTrue(runCatching { resolver().lookup("example.com") }.exceptionOrNull() is UnknownHostException)
    }

    @Test fun persistentCopiesResolveAcrossStoreInstancesAndAreNotDownloadedAgain() = runBlocking {
        val article = UUID.randomUUID().toString()
        val url = "https://example.com/photo.png"
        val markdown = "![Photo]($url)"
        val bytes = png()
        var calls = 0
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { reference, _ ->
            calls++
            SyncLocalImage(reference, "image/png", bytes)
        }
        assertEquals(OfflineImageReport(1, 1, 1), capture.prepare(article, markdown))
        val reopened = SyncMediaStore(context)
        assertArrayEquals(bytes, reopened.resolveFile(article, url)?.readBytes())
        assertTrue(reopened.resolveMarkdown(article, markdown).contains("file:"))
        assertEquals(OfflineImageReport(1, 1, 0), capture.prepare(article, markdown))
        assertEquals(1, calls)
        assertArrayEquals(bytes, reopened.localImages(article, markdown).single().bytes)
    }

    @Test fun invalidMediaAndFailedDownloadsStayMissingAndAttemptsAreBounded() = runBlocking {
        val article = UUID.randomUUID().toString()
        val raw = (1..10).joinToString("\n") { "![Image](https://example.com/$it.png)" }
        var calls = 0
        val capture = OfflineImageCapture(SyncMediaStore(context)) { reference, limit ->
            calls++
            assertEquals(OfflineImagePolicy.MAX_IMAGE_BYTES, limit)
            SyncLocalImage(reference, "image/png", "not an image".toByteArray())
        }
        assertEquals(OfflineImageReport(10, 0, 0), capture.prepare(article, raw))
        assertEquals(6, calls)
    }

    @Test fun laterRoundsReachImagesBeyondFirstSixFailuresAndSkipExistingCopies() = runBlocking {
        val article = UUID.randomUUID().toString()
        val urls = (1..10).map { "https://example.com/$it.png" }
        val raw = urls.joinToString("\n") { "![Image]($it)" }
        val calls = mutableListOf<String>()
        val bytes = png()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { ref, _ ->
            calls += ref
            if (ref in urls.take(6)) null else SyncLocalImage(ref, "image/png", bytes)
        }
        assertEquals(OfflineImageReport(10, 0, 0), capture.prepare(article, raw, round = 0))
        assertEquals(urls.take(6), calls.toList())
        calls.clear()
        assertEquals(OfflineImageReport(10, 4, 4), capture.prepare(article, raw, round = 1))
        assertEquals(urls.drop(6), calls.take(4))
        assertEquals(6, calls.size)
        calls.clear()
        assertEquals(OfflineImageReport(10, 4, 0), capture.prepare(article, raw, round = 2))
        assertEquals(6, calls.size)
        assertTrue(calls.none { it in urls.drop(6) })
    }

    @Test fun availabilityChecksCurrentFilesRatherThanHistoricalJobCounts() = runBlocking {
        val article = UUID.randomUUID().toString()
        val ref = "https://example.com/photo.png"
        val markdown = "![Photo]($ref) ![Other](https://example.com/other.png) ![Unsupported](http://example.com/x.png)"
        val store = SyncMediaStore(context)
        assertEquals(OfflineImageAvailability(2, 0, true), inspectOfflineImages(store, article, markdown, true))
        store.saveRestored(article, ref, "image/png", png())
        assertEquals(OfflineImageAvailability(2, 1, false), inspectOfflineImages(store, article, markdown, false))
        assertTrue(requireNotNull(store.resolveFile(article, ref)).delete())
        assertEquals(OfflineImageAvailability(2, 0, false), inspectOfflineImages(store, article, markdown, false))
        assertNull(inspectOfflineImages(store, article, "Plain text", false))
    }

    @Test fun cancellationIsNotTreatedAsMissingImage() = runBlocking {
        val capture = OfflineImageCapture(SyncMediaStore(context)) { _, _ ->
            throw CancellationException("interrupted")
        }
        assertTrue(runCatching {
            capture.prepare(UUID.randomUUID().toString(), "![x](https://example.com/x.png)")
        }.exceptionOrNull() is CancellationException)
    }
}
