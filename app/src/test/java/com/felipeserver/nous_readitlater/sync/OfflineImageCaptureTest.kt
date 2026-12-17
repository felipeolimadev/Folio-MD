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

    @Test fun relativeAndProtocolRelativeImagesRequireAnEligibleHttpsBase() {
        val markdown = """
            ![relative](../images/relative.png)
            ![root](/assets/root.png)
            ![protocol](//cdn.example.com/protocol.png)
            ![insecure](http://example.com/insecure.png)
            ![data](data:image/png;base64,AAAA)
            ![scheme](javascript:alert(1))
        """.trimIndent()
        val base = "https://example.com/articles/story"

        assertTrue(OfflineImagePolicy.references(markdown).isEmpty())
        assertEquals(
            listOf("../images/relative.png", "/assets/root.png", "//cdn.example.com/protocol.png"),
            OfflineImagePolicy.references(markdown, base),
        )
        assertEquals("https://example.com/images/relative.png",
            OfflineImagePolicy.resolveUrl("../images/relative.png", base))
        assertEquals("https://example.com/assets/root.png",
            OfflineImagePolicy.resolveUrl("/assets/root.png", base))
        assertEquals("https://cdn.example.com/protocol.png",
            OfflineImagePolicy.resolveUrl("//cdn.example.com/protocol.png", base))
        assertNull(OfflineImagePolicy.resolveUrl("../images/relative.png", "http://example.com/story"))
        assertNull(OfflineImagePolicy.resolveUrl("../images/relative.png", "https://example.com:8443/story"))
        assertNull(OfflineImagePolicy.resolveUrl("../images/relative.png", "https://user:pass@example.com/story"))
        assertNull(OfflineImagePolicy.resolveUrl("http://example.com/insecure.png", base))
        assertNull(OfflineImagePolicy.resolveUrl("data:image/png;base64,AAAA", base))
        assertNull(OfflineImagePolicy.resolveUrl("javascript:alert(1)", base))
        assertNull(OfflineImagePolicy.resolveUrl("#fragment", base))
    }

    @Test fun captureFetchesResolvedUrlsButPersistsOriginalMarkdownReferences() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val markdown = """
            ![relative](../images/relative.png)
            ![root](/assets/root.png)
            ![protocol](//cdn.example.com/protocol.png)
        """.trimIndent()
        val bytes = png()
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", bytes)
        }

        assertEquals(OfflineImageReport(3, 3, 3), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(
            listOf(
                "https://example.com/images/relative.png",
                "https://example.com/assets/root.png",
                "https://cdn.example.com/protocol.png",
            ),
            calls,
        )
        assertArrayEquals(bytes, store.resolveFile(article, "../images/relative.png")?.readBytes())
        assertEquals(
            listOf("../images/relative.png", "/assets/root.png", "//cdn.example.com/protocol.png"),
            store.localImages(article, markdown, base).map { it.originalRef },
        )
        assertTrue(store.resolveMarkdown(article, markdown).contains("file:"))
        assertEquals(OfflineImageAvailability(3, 3, false),
            inspectOfflineImages(store, article, markdown, pending = false, baseUrl = base))
    }

    @Test fun syncStoreDoesNotExportUnpersistedRelativeWebAssets() = runBlocking {
        val store = SyncMediaStore(context)
        val markdown = "![relative](../images/not-captured.png)"

        assertTrue(store.localImages(
            UUID.randomUUID().toString(), markdown, "https://example.com/articles/story",
        ).isEmpty())
    }

    @Test fun referenceStyleImagesResolveDefinitionsCaseInsensitivelyAndSkipFencedCode() {
        val markdown = """
            ![Hero][Hero Image]
            ![Shortcut]
            ![Collapsed][]

            [hero image]: <../images/hero.png> "Hero title"
            [shortcut]: //cdn.example.com/shortcut.png
            [collapsed]: /images/collapsed.png (Collapsed title)
            [normal link][hero image]

            ~~~md
            ![Code][code]
            [code]: https://example.com/code.png
            ~~~
        """.trimIndent()

        assertEquals(
            listOf("../images/hero.png", "//cdn.example.com/shortcut.png", "/images/collapsed.png"),
            OfflineImagePolicy.references(markdown, "https://example.com/articles/story"),
        )
    }

    @Test fun referenceStyleDefinitionsSupportBlockquotesMultilineDestinationsAndTitles() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val markdown = """
            > ![Quoted][Quoted Hero]
            >
            > [quoted hero]:
            >   <../images/quoted.png>
            >   "Quoted title"
            > [normal link][quoted hero]
            >
            > ~~~md
            > [hidden]: https://example.com/hidden.png
            > ~~~
            > ![Hidden][hidden]
            > [empty]:
            > ~~~md
            > [inside]: https://example.com/inside.png
            > ~~~
            > ![Inside][inside]

            ![Multiline][multi]

            [multi]:
              ../images/multi.png
              'Multiline title'

            ![Title][title]

            [title]: ../images/title.png
              (Title on next line)

            [missing]:
              "A title without a destination"
            ![Missing][missing]
        """.trimIndent()
        val expected = listOf(
            "../images/quoted.png", "../images/multi.png", "../images/title.png",
        )
        val bytes = png()
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", bytes)
        }

        assertEquals(expected, OfflineImagePolicy.references(markdown, base))
        assertEquals(OfflineImageReport(3, 3, 3), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(
            listOf(
                "https://example.com/images/quoted.png",
                "https://example.com/images/multi.png",
                "https://example.com/images/title.png",
            ),
            calls,
        )
        val resolved = store.resolveMarkdown(article, markdown)
        assertTrue(resolved.contains("![Quoted](file:"))
        assertTrue(resolved.contains("Quoted title"))
        assertTrue(resolved.contains("![Multiline](file:"))
        assertTrue(resolved.contains("Multiline title"))
        assertTrue(resolved.contains("![Title](file:"))
        assertTrue(resolved.contains("Title on next line"))
        assertTrue(resolved.contains("[normal link][quoted hero]"))
        assertTrue(resolved.contains("[quoted hero]:"))
        assertTrue(resolved.contains("![Hidden][hidden]"))
        assertTrue(resolved.contains("https://example.com/hidden.png"))
        assertEquals(expected, store.localImages(article, markdown, base).map { it.originalRef })
    }

    @Test fun referenceStyleCaptureLocalizesOnlyImageAndPreservesSharedLinkDefinition() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val markdown = """
            ![Hero][shared]
            [normal link][shared]

            [shared]: <../images/hero.png> "Hero title"
        """.trimIndent()
        val bytes = png()
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", bytes)
        }

        assertEquals(OfflineImageReport(1, 1, 1), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(listOf("https://example.com/images/hero.png"), calls)
        val resolved = store.resolveMarkdown(article, markdown)
        assertTrue(resolved.contains("![Hero](file:"))
        assertTrue(resolved.contains("Hero title"))
        assertTrue(resolved.contains("[normal link][shared]"))
        assertTrue(resolved.contains("[shared]: <../images/hero.png>"))
        assertEquals(listOf("../images/hero.png"), store.localImages(article, markdown, base).map { it.originalRef })
    }

    @Test fun htmlPictureSrcAndSrcsetResolveWhileScriptPreCommentsAndCodeStayIgnored() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val markdown = """
            <picture>
              <source srcset="../images/hero.png?width=640&amp;format=png 1x, //cdn.example.com/hero@2x.png 2x" type="image/png">
              <img src="../images/hero.png" alt="Hero">
            </picture>
            <img src="/assets/root.png" srcset="/assets/root-1.png 1x, /assets/root-2.png 2x" alt="Root">
            <!-- <img src="https://example.com/comment.png"> -->
            <script>const example = '<img src="https://example.com/script.png">';</script>
            <pre><img src="https://example.com/pre.png"></pre>

            ~~~html
            <img src="https://example.com/code.png">
            ~~~
        """.trimIndent()
        val expected = listOf(
            "../images/hero.png?width=640&amp;format=png",
            "//cdn.example.com/hero@2x.png",
            "../images/hero.png",
            "/assets/root.png",
            "/assets/root-1.png",
            "/assets/root-2.png",
        )
        val bytes = png()
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", bytes)
        }

        assertEquals(expected, OfflineImagePolicy.references(markdown, base))
        assertEquals(OfflineImageReport(6, 6, 6), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(
            listOf(
                "https://example.com/images/hero.png?width=640&format=png",
                "https://cdn.example.com/hero@2x.png",
                "https://example.com/images/hero.png",
                "https://example.com/assets/root.png",
                "https://example.com/assets/root-1.png",
                "https://example.com/assets/root-2.png",
            ),
            calls,
        )
        val resolved = store.resolveMarkdown(article, markdown)
        assertEquals(6, Regex("file:").findAll(resolved).count())
        assertTrue(resolved.contains(" 1x, "))
        assertTrue(resolved.contains(" 2x"))
        assertTrue(resolved.contains("alt=" + '"' + "Hero" + '"'))
        assertTrue(resolved.contains("script.png"))
        assertTrue(resolved.contains("pre.png"))
        assertTrue(resolved.contains("comment.png"))
        assertTrue(resolved.contains("code.png"))
        assertEquals(expected, store.localImages(article, markdown, base).map { it.originalRef })
    }

    @Test fun htmlSourceSrcsetIsCapturedOnlyInsidePicture() {
        val markdown = """
            <source srcset="../outside.png 1x">
            <audio><source srcset="../audio.png 1x"></audio>
            <picture>
              <source srcset="../inside.png 1x">
              <img src="../fallback.png">
            </picture>
            <source srcset="../after.png 2x">
        """.trimIndent()

        assertEquals(
            listOf("../inside.png", "../fallback.png"),
            OfflineImagePolicy.references(markdown, "https://example.com/articles/story"),
        )
    }

    @Test fun inlinePictureKeepsSourceContextAcrossItsHtmlNode() {
        val markdown = """Inline <picture><source srcset="../inline-source.png 1x"><img src="../inline-fallback.png"></picture> text."""

        assertEquals(
            listOf("../inline-source.png", "../inline-fallback.png"),
            OfflineImagePolicy.references(markdown, "https://example.com/articles/story"),
        )
    }

    @Test fun pictureSourcesResolveForFetchButRetainRawStorageKeys() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val markdown = """
            <picture>
              <source srcset="../inline-source.png 1x">
              <img src="../inline-fallback.png">
            </picture>
        """.trimIndent()
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", png())
        }

        assertEquals(OfflineImageReport(2, 2, 2), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(
            listOf("https://example.com/inline-source.png", "https://example.com/inline-fallback.png"),
            calls,
        )
        assertEquals(
            listOf("../inline-source.png", "../inline-fallback.png"),
            store.localImages(article, markdown, base).map { it.originalRef },
        )
    }

    @Test fun htmlSrcsetRejectsZeroWidthAndDensityDescriptors() {
        val markdown = """
            <img srcset="../zero-density.png 0x, ../valid-density.png 2x">
            <img srcset="../zero-width.png 0w, ../valid-width.png 320w">
        """.trimIndent()

        assertTrue(
            OfflineImagePolicy.references(markdown, "https://example.com/articles/story").isEmpty(),
        )
    }

    @Test fun videoPosterIsCapturedButVideoSourceIsNot() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val poster = "../media/poster.png"
        val markdown = """
            <video poster="$poster" src="https://example.com/movie.mp4" srcset="../media/video-preview.png 1x">
                <source src="https://example.com/movie.webm" srcset="../media/source-preview.png 1x"
                    data-srcset="../media/video-lazy-1.png 1x, ../media/video-lazy-2.png 2x">
            </video>
        """.trimIndent()
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", png())
        }

        assertEquals(listOf(poster), OfflineImagePolicy.references(markdown, base))
        assertEquals(OfflineImageReport(1, 1, 1), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(listOf("https://example.com/media/poster.png"), calls)
        assertNotNull(store.resolveFile(article, poster))
        val rendered = store.resolveMarkdown(article, markdown)
        assertTrue(rendered.contains("poster=" + '"' + "file:"))
        assertTrue(rendered.contains("src=" + '"' + "https://example.com/movie.mp4"))
    }

    @Test fun htmlLazyDataSrcIsPromotedToSrcWhenNoActiveSourceExists() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val raw = "../media/lazy.png"
        val markdown = """<img data-src = '$raw' alt="Lazy image">"""
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", png())
        }

        assertEquals(listOf(raw), OfflineImagePolicy.references(markdown, base))
        assertEquals(OfflineImageReport(1, 1, 1), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(listOf("https://example.com/media/lazy.png"), calls)
        val rendered = store.resolveMarkdown(article, markdown)
        assertTrue(rendered.contains("<img src = 'file:"))
        assertTrue(rendered.contains("alt=" + '"' + "Lazy image" + '"'))
        assertFalse(rendered.contains("data-src"))
        assertEquals(raw, store.localImages(article, markdown, base).single().originalRef)
    }

    @Test fun htmlLazyDataSrcOverridesPlaceholderSrcButKeepsRawLazyKey() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val raw = "../media/lazy.png"
        val markdown = """<img src="/placeholder.gif" data-src="$raw" alt="Lazy image">"""
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", png())
        }

        assertEquals(listOf(raw), OfflineImagePolicy.references(markdown, base))
        assertEquals(OfflineImageReport(1, 1, 1), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(listOf("https://example.com/media/lazy.png"), calls)
        val rendered = store.resolveMarkdown(article, markdown)
        assertTrue(rendered.contains("src=" + '"' + "file:"))
        assertTrue(rendered.contains("data-src=" + '"' + raw + '"'))
        assertFalse(rendered.contains("placeholder.gif"))
        assertEquals(raw, store.localImages(article, markdown, base).single().originalRef)
    }

    @Test fun lazySrcsetIsPromotedOrReplacesPlaceholderOnlyWhenAllCandidatesAreLocal() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val sourceOne = "../images/source-1.png?width=640&amp;format=png"
        val sourceTwo = "../images/source-2.png?width=1280&amp;format=png"
        val imageOne = "../images/image-1.png"
        val imageTwo = "../images/image-2.png"
        val videoOne = "../video/fallback-1.png"
        val ignoredDiv = "../images/ignored-div.png"
        val markdown = """
            <picture>
              <source data-srcset="$sourceOne 640w, $sourceTwo 1280w" sizes="100vw" type="image/png">
              <img srcset="/placeholder-1.png 1x, /placeholder-2.png 2x"
                   data-srcset="$imageOne 1x, $imageTwo 2x" sizes="100vw" alt="Responsive">
            </picture>
            <div data-srcset="$ignoredDiv 1x"></div>
            <video><source data-srcset="$videoOne 1x, ../video/fallback-2.png 2x"></video>
        """.trimIndent()
        val expected = listOf(sourceOne, sourceTwo, imageOne, imageTwo)
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", png())
        }

        assertEquals(expected, OfflineImagePolicy.references(markdown, base))
        assertEquals(OfflineImageReport(4, 4, 4), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(
            listOf(
                "https://example.com/images/source-1.png?width=640&format=png",
                "https://example.com/images/source-2.png?width=1280&format=png",
                "https://example.com/images/image-1.png",
                "https://example.com/images/image-2.png",
            ),
            calls,
        )
        val resolved = store.resolveMarkdown(article, markdown)
        assertTrue(resolved.contains("<source srcset=" + '"' + "file:"))
        assertFalse(resolved.contains("<source data-srcset=" + '"' + sourceOne))
        assertTrue(resolved.contains("<video><source data-srcset=" + '"' + videoOne))
        assertTrue(resolved.contains("srcset=" + '"' + "file:"))
        assertTrue(resolved.contains("data-srcset=" + '"' + "$imageOne 1x, $imageTwo 2x" + '"'))
        assertTrue(resolved.contains("sizes=" + '"' + "100vw" + '"'))
        assertTrue(resolved.contains("type=" + '"' + "image/png" + '"'))
        assertTrue(resolved.contains("alt=" + '"' + "Responsive" + '"'))
        assertTrue(resolved.contains("640w, "))
        assertTrue(resolved.contains("1280w"))
        assertTrue(resolved.contains(ignoredDiv))
        assertTrue(resolved.contains(videoOne))
        assertNotNull(store.resolveFile(article, sourceOne))
        assertNull(store.resolveFile(article, "https://example.com/images/source-1.png?width=640&format=png"))
        assertEquals(expected, store.localImages(article, markdown, base).map { it.originalRef })
    }

    @Test fun ordinaryImgSrcFallbackIsCapturedAlongsideLazySrcset() {
        val markdown = """
            <picture>
              <source data-srcset="../images/one.webp 1x, ../images/two.webp 2x">
              <img src="../images/fallback.png" srcset="/placeholder.png 1x"
                   data-srcset="../images/one.png 1x, ../images/two.png 2x">
            </picture>
        """.trimIndent()

        assertEquals(
            listOf(
                "../images/one.webp", "../images/two.webp",
                "../images/fallback.png", "../images/one.png", "../images/two.png",
            ),
            OfflineImagePolicy.references(markdown, "https://example.com/articles/story"),
        )
    }

    @Test fun lazySrcsetRemainsEntirelyUnchangedWhenAnyCandidateIsUnavailable() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val first = "../images/available.png"
        val missing = "../images/missing.png"
        val markdown = """<img srcset="/placeholder.png 1x, /placeholder@2x.png 2x" data-srcset="$first 1x, $missing 2x">"""
        var calls = 0
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls++
            if (url.endsWith("missing.png")) null else SyncLocalImage(url, "image/png", png())
        }

        assertEquals(OfflineImageReport(2, 1, 1), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(2, calls)
        assertEquals(markdown, store.resolveMarkdown(article, markdown))
        assertNotNull(store.resolveFile(article, first))
        assertNull(store.resolveFile(article, missing))
    }

    @Test fun ambiguousOrInvalidSrcsetCandidatesAreIgnoredConservatively() {
        val markdown = """
            <img src="../safe.png" srcset="data:image/png;base64,AAAA 1x, ../other.png 2x">
            <img srcset="../one.png, ../two.png">
            <img srcset="../valid.png 640w">
            <img data-src="javascript:alert(1)">
            <source data-src="../ignored-source.png">
            <video data-src="../ignored-video.png"></video>
        """.trimIndent()

        assertEquals(
            listOf("../safe.png", "../valid.png"),
            OfflineImagePolicy.references(markdown, "https://example.com/articles/story"),
        )
    }

    @Test fun htmlCharacterReferencesDecodeForFetchButPreserveRawStorageKey() = runBlocking {
        val article = UUID.randomUUID().toString()
        val base = "https://example.com/articles/story"
        val raw = "../images/photo.png?width=640&amp;format=webp"
        val fetchUrl = "https://example.com/images/photo.png?width=640&format=webp"
        assertEquals(fetchUrl, OfflineImagePolicy.resolveUrl(raw, base))
        assertEquals(fetchUrl, OfflineImagePolicy.resolveUrl(
            "../images/photo.png?width=640&#38;format=webp", base))
        assertEquals(fetchUrl, OfflineImagePolicy.resolveUrl(
            "../images/photo.png?width=640&#x26;format=webp", base))
        assertEquals("https://example.com/images/photo.png",
            OfflineImagePolicy.resolveUrl("https&#58;//example.com/images/photo.png", base))
        assertNull(OfflineImagePolicy.resolveUrl("javascript&#58;alert(1)", base))
        assertNull(OfflineImagePolicy.resolveUrl("javascript&colon;alert(1)", base))
        assertNull(OfflineImagePolicy.resolveUrl("../images/photo&#32;bad.png", base))

        val markdown = """<img src="$raw" alt="Photo">"""
        val calls = mutableListOf<String>()
        val store = SyncMediaStore(context)
        val capture = OfflineImageCapture(store) { url, _ ->
            calls += url
            SyncLocalImage(url, "image/png", png())
        }
        assertEquals(OfflineImageReport(1, 1, 1), capture.prepare(article, markdown, baseUrl = base))
        assertEquals(listOf(fetchUrl), calls)
        assertNotNull(store.resolveFile(article, raw))
        assertNull(store.resolveFile(article, fetchUrl))
        assertEquals(raw, store.localImages(article, markdown, base).single().originalRef)
        assertTrue(store.resolveMarkdown(article, markdown).contains("src=" + '"' + "file:"))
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
