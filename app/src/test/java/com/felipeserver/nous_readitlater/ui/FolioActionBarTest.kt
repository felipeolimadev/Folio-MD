package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
        compose.onNodeWithText("Parar").assertExists()
        compose.onNodeWithText("Parar").performClick()
        compose.onNodeWithText("Índice").performClick()
        compose.runOnIdle { assertEquals(ReaderActionPanel.Index, panel) }
        compose.onNodeWithText("Notas").performClick()
        compose.runOnIdle { assertEquals(ReaderActionPanel.Notes, panel) }
        compose.onNodeWithText("Ações").performClick()
        compose.runOnIdle { assertEquals(ReaderActionPanel.Actions, panel) }
        compose.onNodeWithContentDescription("Ações de leitura").performClick()
        compose.onNodeWithText("Ouvir").assertDoesNotExist()
    }
}
