package com.felipeserver.nous_readitlater.ui

import android.app.Application
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.FolioPalette
import com.felipeserver.nous_readitlater.FolioSelectionDockContent
import com.felipeserver.nous_readitlater.FolioTheme
import com.felipeserver.nous_readitlater.ReaderTextActions
import com.felipeserver.nous_readitlater.folioSelectedTextActions
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReaderTextActionsTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun definitionSearchUsesOnlyTheSelectedText() {
        val intent = ReaderTextActions.definitionSearchIntent("  neural\n networks  ")

        assertEquals(Intent.ACTION_WEB_SEARCH, intent?.action)
        assertEquals("define neural networks", intent?.getStringExtra(SearchManager.QUERY))
        assertNull(intent?.getStringExtra(Intent.EXTRA_TEXT))
        assertNull(intent?.getStringExtra(Intent.EXTRA_PROCESS_TEXT))
    }

    @Test
    fun translationUsesOnlyTheSelectedExcerptAndMarksItReadOnly() {
        val selected = "The selected paragraph, not the article body."
        val intent = ReaderTextActions.translationIntent("  $selected  ")

        assertEquals(Intent.ACTION_PROCESS_TEXT, intent?.action)
        assertEquals("text/plain", intent?.type)
        assertEquals(selected, intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString())
        assertTrue(intent?.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false) == true)
        assertNull(intent?.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun externalTextActionsRejectBlankAndOversizedSelections() {
        assertNull(ReaderTextActions.definitionSearchIntent(" \n "))
        assertNull(ReaderTextActions.definitionSearchIntent("x".repeat(ReaderTextActions.MAX_DEFINITION_QUERY_CHARS + 1)))
        assertNull(ReaderTextActions.translationIntent(" \n "))
        assertNull(ReaderTextActions.translationIntent("x".repeat(ReaderTextActions.MAX_TRANSLATION_SELECTION_CHARS + 1)))
    }

    @Test
    fun selectedTextActionsRenderAccessiblyInLightAndDark() {
        var darkTheme by mutableStateOf(false)
        val actions = folioSelectedTextActions(context, "Extensions of the mind")

        compose.setContent {
            FolioTheme(darkTheme = darkTheme, reduceTransparency = true, reduceMotion = true) {
                Surface(color = FolioPalette.Canvas) {
                    FolioSelectionDockContent(actions)
                }
            }
        }

        assertActionNodes()
        capture("folio-text-actions-light")
        compose.runOnIdle { darkTheme = true }
        compose.waitForIdle()
        assertActionNodes()
        capture("folio-text-actions-dark")
    }

    private fun assertActionNodes() {
        compose.onNodeWithTag("folio-selection-dock", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Definir", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Traduzir", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Pesquisar definição do trecho selecionado", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Escolher um aplicativo para traduzir somente o trecho selecionado", useUnmergedTree = true,
        ).assertIsDisplayed()
    }

    private fun capture(name: String) {
        val file = File("build/outputs/roborazzi/previews/$name.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag("folio-selection-dock", useUnmergedTree = true)
            .captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }
}
