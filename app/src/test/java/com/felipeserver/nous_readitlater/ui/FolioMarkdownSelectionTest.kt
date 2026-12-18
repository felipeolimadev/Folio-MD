package com.felipeserver.nous_readitlater.ui

import android.app.Application
import android.widget.Magnifier
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.felipeserver.nous_readitlater.*
import com.github.takahirom.roborazzi.*
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.io.File
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi", shadows = [SelectionTestMagnifierShadow::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FolioMarkdownSelectionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectionMenuSavesActualRenderedTextWithoutClipboard() = exercise(false, "light")
    @Test fun selectionMenuDark() = exercise(true, "dark")
    @Test fun selectionDockRemainsAccessibleAt320DpAnd200PercentFontScale() =
        exercise(false, "compact-200", widthDp = 320, fontScale = 2f)

    private fun exercise(
        dark: Boolean,
        suffix: String,
        widthDp: Int? = null,
        fontScale: Float = 1f,
    ) {
        var quote: String? = null
        var highlight: String? = null
        var block: Int? = null
        val saved = mutableStateOf<Map<Int, List<String>>>(emptyMap())
        val markdown = "# Neuralink\n\nA thought worth saving.\n\n**Extensions** of the mind."
        val document = ReaderDocument(parseMarkdown(markdown), null)
        val progress = mutableStateOf(61f)
        compose.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(baseDensity.density, fontScale)) {
                val selection = remember { SelectionState() }
                FolioTheme(darkTheme = dark, reduceMotion = true) {
                    val actions = rememberFolioDockSelectionActions(selection,
                        onNote = { quote = it },
                        onHighlight = { text, item -> highlight = text; block = item; if (item != null) saved.value = mapOf(item to listOf(text)) },
                        highlightMatches = { text, item -> if (saved.value[item]?.contains(text) == true) listOf("test") else emptyList() },
                        onRemoveHighlight = { ids -> if ("test" in ids) saved.value = emptyMap() })
                    val rootModifier = if (widthDp == null) Modifier.fillMaxSize()
                        else Modifier.width(widthDp.dp).height(700.dp)
                    Box(rootModifier.background(FolioPalette.Canvas).testTag("selection-preview-root")) {
                        Column(Modifier.fillMaxSize()) {
                            Spacer(Modifier.height(150.dp))
                            MarkdownArticle(markdown, MarkdownRenderer.MATERIAL, Modifier.fillMaxSize().padding(horizontal = 20.dp),
                                document = document, managedDocument = true, selectionState = selection, savedHighlightFragments = saved.value)
                        }
                        ReadingProgressIndicator(progress.value, 189, 0.dp, modifier = Modifier.align(Alignment.BottomCenter), selectionActions = actions)
                    }
                }
            }
        }
        compose.onNodeWithText("61% lido").assertIsDisplayed()
        fun select() {
            compose.onNodeWithText("Neuralink").performTouchInput { longClick(center) }
            compose.onNodeWithTag("folio-selection-dock").assertIsDisplayed()
            compose.onNodeWithText("61% lido").assertDoesNotExist()
            compose.onNodeWithTag("folio-selection-menu").assertDoesNotExist()
            compose.onNodeWithContentDescription("Salvar como nota").assertHasClickAction()
        }
        select()
        val dockBounds = compose.onNodeWithTag("folio-selection-dock").getUnclippedBoundsInRoot()
        assertTrue("Contextual dock must remain at the bottom: $dockBounds", dockBounds.bottom.value > 600f)
        compose.onNodeWithContentDescription("Selecionar tudo").assertDoesNotExist()
        compose.onNodeWithContentDescription("Ouvir trecho").assertDoesNotExist()
        val file = File("build/outputs/roborazzi/previews/selection-$suffix.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag("selection-preview-root").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        compose.onNodeWithContentDescription("Salvar como nota").performTouchInput { click(center) }
        compose.runOnIdle { assertEquals("Neuralink", quote) }
        compose.onNodeWithTag("folio-selection-dock").assertDoesNotExist()
        compose.onNodeWithText("61% lido").assertIsDisplayed()
        select()
        compose.runOnIdle { progress.value = 62f }
        compose.onNodeWithContentDescription("Cancelar seleção").performClick()
        compose.onNodeWithText("62% lido").assertIsDisplayed()
        compose.runOnIdle { progress.value = 61f }
        select()
        compose.onNodeWithContentDescription("Salvar destaque").performClick()
        compose.runOnIdle { assertEquals("Neuralink", highlight); assertTrue("Selection carries the actual block", block != null) }
        compose.onNodeWithTag("folio-selection-dock").assertDoesNotExist()
        val highlightedFile = File("build/outputs/roborazzi/previews/highlight-$suffix.png").absoluteFile
        compose.onNodeWithTag("selection-preview-root").captureRoboImage(highlightedFile, RoborazziOptions(taskType = RoborazziTaskType.Record))
        select()
        compose.onNodeWithContentDescription("Remover destaque").assertIsDisplayed()
        compose.onNodeWithContentDescription("Salvar destaque").assertDoesNotExist()
        val removeFile = File("build/outputs/roborazzi/previews/highlight-remove-$suffix.png").absoluteFile
        compose.onNodeWithTag("selection-preview-root").captureRoboImage(removeFile, RoborazziOptions(taskType = RoborazziTaskType.Record))
        compose.onNodeWithContentDescription("Remover destaque").performTouchInput { click(center) }
        compose.runOnIdle { assertTrue(saved.value.isEmpty()) }
        select()
        compose.onNodeWithContentDescription("Salvar destaque").assertIsDisplayed()
        compose.onNodeWithContentDescription("Copiar").performClick()
        compose.runOnIdle {
            val clipboard = ApplicationProvider.getApplicationContext<Context>().getSystemService(ClipboardManager::class.java)
            assertEquals("Neuralink", clipboard?.primaryClip?.getItemAt(0)?.text?.toString())
        }
    }

    @Test fun menuPositionFlipsAndStaysInsideViewport() {
        val viewport = IntSize(393, 700)
        val menu = IntSize(340, 64)
        assertEquals(IntOffset(27, 222), folioSelectionMenuPosition(Rect(100f, 300f, 293f, 330f), viewport, menu, 12, 14))
        assertEquals(IntOffset(12, 54), folioSelectionMenuPosition(Rect(0f, 10f, 100f, 40f), viewport, menu, 12, 14))
        assertEquals(IntOffset(41, 522), folioSelectionMenuPosition(Rect(360f, 600f, 393f, 640f), viewport, menu, 12, 14))
        assertNull(folioSelectionMenuPosition(Rect(30f, 730f, 100f, 760f), viewport, menu, 12, 14))
        assertEquals(Rect(0f, 10f, 100f, 40f), folioToolbarSelectionBounds(Rect(0f, 10f, 100f, 140f)))
        assertEquals(IntOffset(12, 73), folioSelectionMenuPosition(Rect(0f, 10f, 100f, 40f),
            viewport, menu, 12, 8, handleClearance = 25))
    }
}

// Robolectric 4.18.1 has no Magnifier shadow. Its Android 35 implementation
// creates a popup without a native Surface and throws on dismiss. Stub only
// the optical popup; the long press, selection, toolbar and action stay real.
@Implements(Magnifier::class)
class SelectionTestMagnifierShadow {
    @Implementation fun show(sourceCenterX: Float, sourceCenterY: Float) = Unit
    @Implementation fun show(sourceCenterX: Float, sourceCenterY: Float, magnifierCenterX: Float, magnifierCenterY: Float) = Unit
    @Implementation fun update() = Unit
    @Implementation fun dismiss() = Unit
}



