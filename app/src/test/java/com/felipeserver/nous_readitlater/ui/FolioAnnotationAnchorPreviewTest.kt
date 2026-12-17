package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.felipeserver.nous_readitlater.FolioAnnotationCard
import com.felipeserver.nous_readitlater.FolioPalette
import com.felipeserver.nous_readitlater.FolioTheme
import com.felipeserver.nous_readitlater.data.ReaderAnnotationEntity
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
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
class FolioAnnotationAnchorPreviewTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun unresolvedAnchorStateIsVisibleInLightAndDark() {
        var darkTheme by mutableStateOf(false)
        var opened = false
        val note = ReaderAnnotationEntity(
            articleId = "sample",
            id = "unresolved",
            quote = "A quotation that moved after the article changed.",
            note = "A note remains safe.",
            block = 1,
            createdAt = 0L,
        )

        compose.setContent {
            FolioTheme(darkTheme = darkTheme, reduceTransparency = true, reduceMotion = true) {
                Surface(color = FolioPalette.Canvas) {
                    FolioAnnotationCard(note, onOpen = { opened = true }, anchorUnavailable = true)
                }
            }
        }

        assertStatusVisible()
        capture("folio-annotation-anchor-unresolved-light")
        compose.runOnIdle { darkTheme = true }
        compose.waitForIdle()
        assertStatusVisible()
        capture("folio-annotation-anchor-unresolved-dark")
        compose.onNodeWithTag("annotation-card-unresolved", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    private fun assertStatusVisible() {
        compose.onNodeWithTag("annotation-card-unresolved", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(
            "Trecho não localizado com segurança. A anotação foi preservada.",
        ).assertIsDisplayed()
    }

    private fun capture(name: String) {
        val file = File("build/outputs/roborazzi/previews/$name.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag("annotation-card-unresolved", useUnmergedTree = true)
            .captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }
}
