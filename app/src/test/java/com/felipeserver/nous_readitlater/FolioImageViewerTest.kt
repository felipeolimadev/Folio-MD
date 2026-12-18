package com.felipeserver.nous_readitlater

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import com.felipeserver.nous_readitlater.markdown.MaterialMarkdownBlock
import com.felipeserver.nous_readitlater.markdown.ReaderMarkdownStyle
import org.intellij.markdown.MarkdownElementTypes
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FolioImageViewerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun composeLinkAnnotationDispatchesWithoutSelectionContainer() {
        var opened: String? = null
        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                Text(annotatedTestLink { opened = it })
            }
        }
        compose.onNodeWithText("Open link", useUnmergedTree = true).performTouchInput { click() }
        compose.runOnIdle { assertEquals("https://folio.invalid/#details", opened) }
    }

    @Test fun materialMarkdownLinkDispatchesThroughReaderSelectionHost() {
        var opened: String? = null
        val markdown = "[Open link](https://folio.invalid/#details)"
        val parsed = parseMarkdown(markdown) as com.felipeserver.nous_readitlater.markdown.State.Success
        val paragraph = parsed.node.children.first { it.type == MarkdownElementTypes.PARAGRAPH }
        compose.setContent {
            val selection = remember { SelectionState() }
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                CompositionLocalProvider(
                    LocalUriHandler provides object : UriHandler {
                        override fun openUri(uri: String) { opened = uri }
                    },
                    LocalReaderBlockHighlight provides ReaderBlockHighlight(1, emptyList(), Color.Transparent),
                ) {
                    FolioDockSelectionHost(selection) {
                        SelectionContainer(state = selection) {
                            MaterialMarkdownBlock(
                                node = paragraph,
                                state = parsed,
                                styles = ReaderMarkdownStyle(
                                    body = MaterialTheme.typography.bodyLarge,
                                    headings = emptyList(),
                                    code = MaterialTheme.typography.bodyMedium,
                                    quote = MaterialTheme.typography.bodyMedium,
                                ),
                                onImageClick = {},
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Open link", useUnmergedTree = true).performClickAtTextOffset(1)
        compose.runOnIdle { assertEquals("https://folio.invalid/#details", opened) }
    }

    @Test fun composeLinkAnnotationDispatchesInsideSelectionContainer() {
        var opened: String? = null
        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                SelectionContainer {
                    Text(annotatedTestLink { opened = it })
                }
            }
        }
        compose.onNodeWithText("Open link", useUnmergedTree = true).performTouchInput { click() }
        compose.runOnIdle { assertEquals("https://folio.invalid/#details", opened) }
    }

    @Test fun fitUsesContainScaleAndRejectsUnknownIntrinsicSizes() {
        assertEquals(Size(300f, 150f), fittedImageViewerSize(Size(1200f, 600f), Size(300f, 300f)))
        assertEquals(Size.Zero, fittedImageViewerSize(Size.Unspecified, Size(300f, 300f)))
        assertEquals(Size.Zero, fittedImageViewerSize(Size(120f, 80f), Size.Zero))
    }

    @Test fun pinchZoomKeepsTheFocalPointUnderTheGestureCentroid() {
        val zoomedAroundRightSide = imageViewerOffsetForGesture(
            offset = Offset.Zero,
            currentScale = 1f,
            nextScale = 2f,
            centroid = Offset(75f, 50f),
            panChange = Offset.Zero,
            fittedImage = Size(100f, 100f),
            viewport = Size(100f, 100f),
        )
        assertEquals(-25f, zoomedAroundRightSide.x, 0.001f)
        assertEquals(0f, zoomedAroundRightSide.y, 0.001f)

        val zoomedAroundCenter = imageViewerOffsetForGesture(
            offset = Offset.Zero,
            currentScale = 1f,
            nextScale = 2f,
            centroid = Offset(50f, 50f),
            panChange = Offset.Zero,
            fittedImage = Size(100f, 100f),
            viewport = Size(100f, 100f),
        )
        assertEquals(0f, zoomedAroundCenter.x, 0.001f)
        assertEquals(0f, zoomedAroundCenter.y, 0.001f)
    }

    @Test fun zoomAndPanStayInsideTheImageBounds() {
        assertEquals(6f, nextImageViewerScale(5f, 2f), 0f)
        assertEquals(1f, nextImageViewerScale(2f, 0.1f), 0f)
        val landscape = clampImageViewerPan(
            Offset(400f, -100f), 2f, Size(200f, 100f), Size(200f, 200f),
        )
        assertEquals(100f, landscape.x, 0.001f)
        assertEquals(0f, landscape.y, 0.001f)

        val square = clampImageViewerPan(
            Offset(80f, 90f), 2f, Size(100f, 100f), Size(100f, 100f),
        )
        assertEquals(50f, square.x, 0.001f)
        assertEquals(50f, square.y, 0.001f)

        val fitted = clampImageViewerPan(
            Offset(40f, 50f), 1f, Size(200f, 100f), Size(200f, 200f),
        )
        assertEquals(0f, fitted.x, 0.001f)
        assertEquals(0f, fitted.y, 0.001f)
    }

    @Test fun viewerSurfaceKeepsAccessibleCloseActionAndProducesPreview() {
        var dismissed = false
        var shared = false
        var saved = false
        val bitmap = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.rgb(31, 48, 46))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(189, 173, 130) }
        canvas.drawCircle(860f, 220f, 150f, paint)
        paint.color = android.graphics.Color.rgb(94, 120, 108)
        canvas.drawRoundRect(110f, 360f, 1090f, 760f, 70f, 70f, paint)

        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                FolioImageViewerSurface(
                    painter = BitmapPainter(bitmap.asImageBitmap()),
                    loading = false,
                    failed = false,
                    onDismiss = { dismissed = true },
                    onShare = { shared = true },
                    onSave = { saved = true },
                )
            }
        }
        compose.onNodeWithTag("folio-image-viewer").assertExists()
        compose.onNodeWithContentDescription("Fechar imagem").assertHasClickAction()
        compose.onNodeWithContentDescription("Compartilhar imagem").assertHasClickAction()
        compose.onNodeWithContentDescription("Salvar imagem").assertHasClickAction()
        val file = File("build/outputs/roborazzi/previews/folio-image-viewer.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag("folio-image-viewer").captureRoboImage(
            file,
            RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
        compose.onNodeWithContentDescription("Compartilhar imagem").performClick()
        compose.onNodeWithContentDescription("Salvar imagem").performClick()
        compose.onNodeWithContentDescription("Fechar imagem").performClick()
        compose.runOnIdle {
            assertTrue(shared)
            assertTrue(saved)
            assertTrue(dismissed)
        }
    }
    @Test fun tappingMarkdownImageOpensViewerAndCloseKeepsReaderScrollState() {
        val markdown = "# Article\n\n![Photo](file:///does-not-exist.png)\n\nA paragraph after the image."
        val document = ReaderDocument(parseMarkdown(markdown), null)
        lateinit var readerState: LazyListState

        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                readerState = rememberLazyListState()
                MarkdownArticle(
                    markdown = markdown,
                    renderer = MarkdownRenderer.MATERIAL,
                    modifier = Modifier.fillMaxSize(),
                    document = document,
                    managedDocument = true,
                    lazyListState = readerState,
                )
            }
        }
        compose.onNodeWithTag("folio-markdown-image").assertExists().assertHasClickAction()
        var before = -1
        var beforeOffset = -1
        compose.runOnIdle {
            before = readerState.firstVisibleItemIndex
            beforeOffset = readerState.firstVisibleItemScrollOffset
        }
        compose.onNodeWithTag("folio-markdown-image").performClick()
        compose.onNodeWithTag("folio-image-viewer").assertExists()
        compose.onNodeWithContentDescription("Fechar imagem").performClick()
        compose.onNodeWithTag("folio-image-viewer").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(before, readerState.firstVisibleItemIndex)
            assertEquals(beforeOffset, readerState.firstVisibleItemScrollOffset)
        }
        compose.onNodeWithTag("markdown-renderer-material").assertExists()
    }

    @Test fun internalFragmentLinkNavigatesToHeading() {
        val markdown = """
            # Article

            [Go to details](#details)

            ## Details

            Details content.
        """.trimIndent().replace("## Details", (1..35).joinToString("\n\n") { "Intervening paragraph $it." } + "\n\n## Details") + "\n\n" + (1..35).joinToString("\n\n") { "Following paragraph $it." }
        val rendered = ReaderInternalLinks.promoteFragmentLinks(markdown)
        val parsed = parseMarkdown(rendered) as com.felipeserver.nous_readitlater.markdown.State.Success
        val navigation = readerNavigationContent(parsed)
        val document = ReaderDocument(parsed, null, navigation)
        lateinit var readerState: LazyListState

        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                val selection = remember { SelectionState() }
                readerState = rememberLazyListState()
                MarkdownArticle(
                    markdown = rendered,
                    renderer = MarkdownRenderer.MATERIAL,
                    modifier = Modifier.fillMaxSize(),
                    document = document,
                    managedDocument = true,
                    lazyListState = readerState,
                    selectionState = selection,
                )
            }
        }

        val detailsItem = navigation.itemForAnchor("details")!!
        val detailsLink = compose.onNodeWithText("Go to details", substring = true, useUnmergedTree = true)
        detailsLink.assertExists()
        compose.runOnIdle { assertTrue(readerState.layoutInfo.visibleItemsInfo.none { it.index == detailsItem }) }
        detailsLink.performClickAtTextOffset(1)
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(readerState.layoutInfo.visibleItemsInfo.any { it.index == detailsItem }) }
    }

    @Test fun footnoteBacklinkReturnsToOriginalReferenceBlock() {
        val markdown = """
            # Article

            [^source]

            ## Details

            Details content.

            [^source]: Footnote explanation.
        """.trimIndent().replace("## Details", (1..35).joinToString("\n\n") { "Intervening paragraph $it." } + "\n\n## Details")
        val rendered = ReaderInternalLinks.promoteFragmentLinks(ReaderFootnotes.expand(markdown))
        val parsed = parseMarkdown(rendered) as com.felipeserver.nous_readitlater.markdown.State.Success
        val navigation = readerNavigationContent(parsed)
        val document = ReaderDocument(parsed, null, navigation)
        lateinit var readerState: LazyListState

        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                val selection = remember { SelectionState() }
                readerState = rememberLazyListState()
                MarkdownArticle(
                    markdown = rendered,
                    renderer = MarkdownRenderer.MATERIAL,
                    modifier = Modifier.fillMaxSize(),
                    document = document,
                    managedDocument = true,
                    lazyListState = readerState,
                    selectionState = selection,
                )
            }
        }

        val sourceItem = navigation.itemForAnchor("folio-footnote-ref-1-1")!!
        val footnoteItem = navigation.itemForAnchor("nota-1")!!
        val referenceLink = compose.onNodeWithText("1", substring = false, useUnmergedTree = true)
        referenceLink.assertExists()
        compose.runOnIdle { assertTrue(readerState.layoutInfo.visibleItemsInfo.none { it.index == footnoteItem }) }
        referenceLink.performClickAtTextOffset(0)
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(readerState.layoutInfo.visibleItemsInfo.any { it.index == footnoteItem })
            assertTrue(readerState.layoutInfo.visibleItemsInfo.none { it.index == sourceItem }) }

        val backlink = compose.onNodeWithText("↩ Voltar", substring = true, useUnmergedTree = true)
        backlink.assertExists()
        backlink.performClickAtTextOffset(0)
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(readerState.layoutInfo.visibleItemsInfo.any { it.index == sourceItem })
            assertTrue(readerState.layoutInfo.visibleItemsInfo.none { it.index == footnoteItem }) }
    }

    @Test fun safeUriHandlerKeepsExternalHttpAndFragmentNavigationSeparate() {
        val external = mutableListOf<String>()
        val internal = mutableListOf<String>()
        val handler = SafeArticleUriHandler(
            openHttpUrl = { external += it },
            openInternalAnchor = { internal += it },
        )

        handler.openUri("#section-one")
        handler.openUri("https://folio.invalid/#section-two")
        handler.openUri("https://example.com/article")
        handler.openUri("javascript:alert(1)")
        handler.openUri("?query=value#not-an-anchor")
        handler.openUri("//cdn.example.com/image.png#fragment")

        assertEquals(listOf("section-one", "section-two"), internal)
        assertEquals(listOf("https://example.com/article"), external)
    }

    @Test fun viewerLoadsPersistedOfflineFileUri() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "folio-viewer-offline-test.png")
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(android.graphics.Color.rgb(130, 150, 120))
        FileOutputStream(file).use { output ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        }

        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                FolioImageViewer(file.toURI().toString(), onDismiss = {})
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("folio-image-viewer-loading").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithTag("folio-image-viewer-error").assertDoesNotExist()
        compose.onNodeWithTag("folio-image-viewer").assertExists()
        compose.onNodeWithContentDescription("Compartilhar imagem").assertExists()
        compose.onNodeWithContentDescription("Salvar imagem").assertExists()
        val preview = File("build/outputs/roborazzi/previews/folio-image-viewer-offline.png").absoluteFile
        preview.parentFile.mkdirs()
        compose.onNodeWithTag("folio-image-viewer").captureRoboImage(
            preview,
            RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
        file.delete()
    }
}

/** Tap the actual glyph bounds, not the center of a full-width paragraph node. */
private fun SemanticsNodeInteraction.performClickAtTextOffset(offset: Int) {
    val layouts = mutableListOf<TextLayoutResult>()
    performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action -> action(layouts) }
    val layout = layouts.singleOrNull() ?: error("Expected exactly one text layout result")
    val text = layout.layoutInput.text
    val textLength = text.length
    require(textLength > 0) { "Cannot click an empty text layout" }
    check(text.getLinkAnnotations(0, textLength).isNotEmpty()) {
        "Expected the rendered text to contain a Markdown link annotation: $text"
    }
    val glyphBounds = layout.getBoundingBox(offset.coerceIn(0, textLength - 1))
    performTouchInput { click(glyphBounds.center) }
}

private fun annotatedTestLink(onOpen: (String) -> Unit) = buildAnnotatedString {
    withLink(
        LinkAnnotation.Url(
            "https://folio.invalid/#details",
            linkInteractionListener = LinkInteractionListener { link ->
                onOpen((link as LinkAnnotation.Url).url)
            },
        ),
    ) { append("Open link") }
}
