package com.felipeserver.nous_readitlater.ui

import android.app.Application
import android.content.Intent
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.fillMaxWidth
import com.felipeserver.nous_readitlater.FolioPalette
import com.felipeserver.nous_readitlater.FolioTheme
import com.felipeserver.nous_readitlater.ReaderCitationShareAction
import com.felipeserver.nous_readitlater.buildReaderCitationText
import com.felipeserver.nous_readitlater.readerCitationShareIntent
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
class ReaderCitationExportTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun citationContainsOnlySelectedQuoteAndVerifiableSourceMetadata() {
        val citation = buildReaderCitationText(
            quote = "  A selected thought.  ",
            title = "  A useful article  ",
            author = "  Ada Lovelace  ",
            url = "https://example.com/articles/useful",
        )

        assertEquals(
            "“A selected thought.”\n\nAda Lovelace. A useful article.\nhttps://example.com/articles/useful",
            citation,
        )
    }

    @Test
    fun invalidUrlIsOmittedAndBlankMetadataGetsSafeFallbacks() {
        val citation = buildReaderCitationText(
            quote = "Quote",
            title = " \n ",
            author = " ",
            url = "https://user:secret@example.com/private",
        )

        assertEquals("“Quote”\n\nArtigo sem título.", citation)
        assertFalse(citation.contains("secret"))
        assertFalse(citation.contains("example.com"))
    }

    @Test
    fun shareIntentContainsOnlyCitationText() {
        val citation = "“Quote”\n\nAuthor. Title.\nhttps://example.com/article"
        val intent = readerCitationShareIntent(citation)

        assertEquals(Intent.ACTION_SEND, intent?.action)
        assertEquals("text/plain", intent?.type)
        assertEquals(citation, intent?.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse(intent?.hasExtra(Intent.EXTRA_STREAM) == true)
        assertNull(readerCitationShareIntent(" \n "))
    }

    @Test
    fun citationShareActionRendersAccessiblyInLightAndDark() {
        var darkTheme by mutableStateOf(false)
        compose.setContent {
            FolioTheme(darkTheme = darkTheme, reduceTransparency = true, reduceMotion = true) {
                Surface(color = FolioPalette.Canvas) {
                    ReaderCitationShareAction(
                        enabled = true,
                        onShare = {},
                        modifier = Modifier.fillMaxWidth().testTag("citation-share-preview"),
                    )
                }
            }
        }

        assertShareAction()
        capture("folio-citation-share-light")
        compose.runOnIdle { darkTheme = true }
        compose.waitForIdle()
        assertShareAction()
        capture("folio-citation-share-dark")
    }

    private fun assertShareAction() {
        compose.onNodeWithText("Compartilhar citação").assertIsDisplayed()
        compose.onNodeWithText(
            "Compartilha somente o trecho e a fonte; sua nota privada não é incluída.",
        ).assertIsDisplayed()
    }

    private fun capture(name: String) {
        val file = File("build/outputs/roborazzi/previews/$name.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag("citation-share-preview", useUnmergedTree = true)
            .captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }
}
