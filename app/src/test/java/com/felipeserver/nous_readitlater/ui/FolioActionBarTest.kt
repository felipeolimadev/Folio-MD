package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.SnackbarDuration
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import java.io.File
import org.junit.Assert.assertTrue
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.*
import com.felipeserver.nous_readitlater.data.ProcessorId
import com.felipeserver.nous_readitlater.ui.components.LocalReaderDockPreviewFrame
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FolioActionBarTest {
    @get:Rule val compose = createComposeRule()

    @Test fun light() = exercise(false, "light")
    @Test fun dark() = exercise(true, "dark")

    @Test fun progressLabelsFollowUpdatesWithReducedMotion() {
        val progress = mutableStateOf(24f)
        compose.setContent {
            FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
                ReadingProgressIndicator(progress.value, 4, 0.dp, useHaze = false)
            }
        }
        compose.onNodeWithText("24% lido").assertExists()
        compose.onNodeWithText("3 min restantes").assertExists()
        compose.runOnIdle { progress.value = 99f }
        compose.onNodeWithText("99% lido").assertExists()
        compose.onNodeWithText("Menos de 1 min").assertExists()
        compose.runOnIdle { progress.value = 100f }
        compose.onNodeWithText("100% lido").assertExists()
        compose.onNodeWithText("Concluído").assertExists()
    }

    @Test fun snackbarWrapsItsContentInsteadOfCoveringReader() {
        val data = object : SnackbarData {
            override val visuals = object : SnackbarVisuals {
                override val message = "Artigo restaurado"
                override val actionLabel: String? = null
                override val withDismissAction = false
                override val duration = SnackbarDuration.Short
            }
            override fun performAction() {}
            override fun dismiss() {}
        }
        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) {
                    GlassSnackbar(data, false, true, 35, 72,
                        Modifier.align(Alignment.BottomCenter).testTag("compact-snackbar"))
                }
            }
        }
        val bounds = compose.onNodeWithTag("compact-snackbar").getUnclippedBoundsInRoot()
        assertTrue("Snackbar must wrap message: $bounds", (bounds.bottom - bounds.top) <= 100.dp)
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test fun dockMorphsBetweenScreensLight() = exerciseMorph(false, "light")

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test fun dockMorphsBetweenScreensDark() = exerciseMorph(true, "dark")

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    private fun exerciseMorph(dark: Boolean, suffix: String) {
        val reading = mutableStateOf(false)
        val previewFrame = mutableStateOf<Float?>(null)
        val selected = mutableStateOf(ReaderScreen.Library)
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("screen-morph-root")) {
                    CompositionLocalProvider(LocalReaderDockPreviewFrame provides previewFrame.value) {
                    ReaderFloatingToolbar(selected.value, 0.dp, { selected.value = it },
                        modifier = Modifier.align(Alignment.BottomCenter),
                        readerMode = reading.value,
                        readingContent = { modifier, height, alpha ->
                            ReadingProgressIndicator(61f, 189, 0.dp, useHaze = false,
                                modifier = modifier.testTag("morph-reading"), embedded = true,
                                collapsedHeight = height, contentAlpha = alpha)
                        })
                    }
                }
            }
        }
        fun capture(state: String) {
            val file = File("build/outputs/roborazzi/previews/dock-morph-$state-$suffix.png").absoluteFile
            file.parentFile.mkdirs()
            compose.onNodeWithTag("screen-morph-root").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        }
        compose.onNodeWithContentDescription("Biblioteca").assertIsDisplayed()
        capture("navigation")
        val capsule = compose.onNodeWithTag("folio-dock-main-capsule")
        val initial = capsule.getUnclippedBoundsInRoot()
        // Sample the real layout at a deterministic fraction. Robolectric's
        // paused frame clock does not reliably flush Android measure/layout.
        compose.runOnIdle { previewFrame.value = .65f }
        compose.waitForIdle()
        val mid = capsule.getUnclippedBoundsInRoot()
        assertTrue("Dock starts expanding: $initial -> $mid", (mid.right - mid.left) > (initial.right - initial.left))
        assertTrue("Dock still expanding: $mid", (mid.right - mid.left) < 353.dp)
        capture("transition")
        // Release the override, and check the real state transition with the
        // normal auto-advancing clock, including both endpoints.
        compose.runOnIdle { previewFrame.value = null; reading.value = true }
        compose.waitForIdle()
        val end = capsule.getUnclippedBoundsInRoot()
        assertTrue((end.right - end.left) > (mid.right - mid.left))
        compose.onNodeWithText("61% lido").assertIsDisplayed()
        compose.onNodeWithContentDescription("Biblioteca").assertDoesNotExist()
        capture("reader")
        compose.runOnIdle { reading.value = false }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Biblioteca").assertIsDisplayed()
        compose.onNodeWithTag("morph-reading").assertDoesNotExist()
        val returned = capsule.getUnclippedBoundsInRoot()
        assertEquals(initial.right - initial.left, returned.right - returned.left)
    }

    private fun exercise(dark: Boolean, suffix: String) {
        var backClicks = 0
        var typographyClicks = 0
        var panel: ReaderActionPanel? = null
        compose.setContent {
            var read by remember { mutableStateOf(false) }
            var typography by remember { mutableStateOf(false) }
            var expanded by remember { mutableStateOf(false) }
            var speaking by remember { mutableStateOf(false) }
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = true) {
                androidx.compose.foundation.layout.Column(Modifier.width(393.dp).background(FolioPalette.Canvas)) {
                    Box(Modifier.testTag("top-actions")) {
                        ReaderTopActions(
                            onBack = { backClicks++ }, showTypographySheet = typography,
                            isRead = read, onTypography = { typographyClicks++; typography = true },
                            onToggleRead = { read = !read }, showArticleMenu = false,
                            onMenu = {}, onDismissMenu = {},
                            article = Article("test", "Artigo de exemplo", "Folio", "", 4),
                            articleDetails = null, selectedProcessorId = ProcessorId.KLEAD.storedValue,
                            selectedMarkdownRenderer = MarkdownRenderer.MIKEPENZ.storedValue,
                            processingProcessor = null, processingError = null, favorite = false,
                            isLinkArticle = false, savedUrl = null, onFavorite = {},
                            onArchiveToggle = {}, onSelectProcessor = {}, onSelectMarkdownRenderer = {},
                            onReprocess = {}, onUseAsPrimary = {}, useRealGlass = false,
                        )
                    }
                    Box(Modifier.testTag("reader-dock").padding(top = 12.dp)) {
                        ReadingProgressIndicator(
                            progress = 24f, articleMinutes = 4, bottomInset = 0.dp,
                            useHaze = false, darkTheme = dark, expanded = expanded,
                            onToggleExpanded = { expanded = !expanded },
                            speechPlaying = speaking, onSpeech = { speaking = !speaking },
                            onPanel = { panel = it },
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("top-actions").captureRoboImage("action-bar-top-$suffix.png")
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.onNodeWithContentDescription("Tipografia da leitura").performClick()
        compose.onNodeWithContentDescription("Marcar como lido").performClick()
        compose.onNodeWithContentDescription("Marcar como não lido").assertExists()
        compose.runOnIdle {
            assertEquals(1, backClicks)
            assertEquals(1, typographyClicks)
        }
        compose.onNodeWithTag("reader-dock").captureRoboImage("action-bar-collapsed-$suffix.png")
        compose.onNodeWithContentDescription("Ações de leitura").performClick()
        compose.onNodeWithText("Ouvir").assertExists()
        compose.onNodeWithTag("reader-dock").captureRoboImage("action-bar-expanded-$suffix.png")
        compose.onNodeWithText("Ouvir").performClick()
        compose.onNodeWithText("Ouvir").assertExists()
        compose.onNodeWithText("Índice").performClick()
        compose.runOnIdle { assertEquals(ReaderActionPanel.Index, panel) }
        compose.onNodeWithText("Notas").performClick()
        compose.runOnIdle { assertEquals(ReaderActionPanel.Notes, panel) }
        compose.onNodeWithText("Buscar").performClick()
        compose.runOnIdle { assertEquals(ReaderActionPanel.Search, panel) }
        compose.onNodeWithContentDescription("Ações de leitura").performClick()
        compose.onNodeWithText("Ouvir").assertDoesNotExist()
    }
}
