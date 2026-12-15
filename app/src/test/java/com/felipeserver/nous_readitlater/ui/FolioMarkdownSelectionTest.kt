package com.felipeserver.nous_readitlater.ui

import android.app.Application
import android.widget.Magnifier
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.felipeserver.nous_readitlater.*
import com.github.takahirom.roborazzi.*
import com.mikepenz.markdown.model.parseMarkdown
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

    private fun exercise(dark: Boolean, suffix: String) {
        var quote: String? = null
        var highlight: String? = null
        var spoken: String? = null
        val markdown = "# Neuralink\n\nA thought worth saving.\n\n**Extensions** of the mind."
        val document = ReaderDocument(parseMarkdown(markdown), null)
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = true) {
                Column(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("selection-preview-root")) {
                    Spacer(Modifier.height(150.dp))
                    MarkdownArticle(markdown, MarkdownRenderer.MIKEPENZ, Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        document = document, managedDocument = true,
                        onQuoteSelected = { quote = it }, onHighlightSelected = { highlight = it },
                        onSpeakSelected = { spoken = it })
                }
            }
        }
        fun select() {
            compose.onNodeWithText("Neuralink").performTouchInput { longClick(center) }
            compose.onNodeWithTag("folio-selection-menu").assertIsDisplayed()
            compose.onNodeWithContentDescription("Salvar como nota").assertHasClickAction()
        }
        select()
        val selectionBounds = compose.onNodeWithText("Neuralink").getUnclippedBoundsInRoot()
        val menuBounds = compose.onNodeWithTag("folio-selection-menu").getUnclippedBoundsInRoot()
        assertTrue("Menu must remain close to the selected word: $menuBounds / $selectionBounds",
            (menuBounds.top - selectionBounds.bottom).value in 0f..65f)
        compose.onNodeWithContentDescription("Selecionar tudo").assertHasClickAction()
        val file = File("build/outputs/roborazzi/previews/selection-$suffix.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag("selection-preview-root").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        compose.onNodeWithContentDescription("Salvar como nota").performTouchInput { click(center) }
        compose.runOnIdle { assertEquals("Neuralink", quote) }
        compose.onNodeWithTag("folio-selection-menu").assertDoesNotExist()
        select()
        compose.onNodeWithContentDescription("Salvar destaque").performClick()
        compose.runOnIdle { assertEquals("Neuralink", highlight) }
        select()
        compose.onNodeWithContentDescription("Ouvir trecho").performClick()
        compose.runOnIdle { assertEquals("Neuralink", spoken) }
        select()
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
