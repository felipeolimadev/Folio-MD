package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.*
import com.felipeserver.nous_readitlater.data.CaptureQueueSummary
import com.felipeserver.nous_readitlater.data.CaptureFailureCode
import com.github.takahirom.roborazzi.*
import org.junit.Assert.assertEquals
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
class FolioCaptureQueueSettingsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun light() = exercise(false, "light")
    @Test fun dark() = exercise(true, "dark")

    @Test fun effectPickerChangesStyle() {
        var selected by androidx.compose.runtime.mutableStateOf(FolioCaptureEffectStyle.Reference)
        compose.setContent {
            FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
                FolioCaptureEffectsPicker(selected) { selected = it }
            }
        }
        compose.onNodeWithText("Reference").assertIsDisplayed()
        compose.onNodeWithText("Elegant").performClick()
        compose.runOnIdle { assertEquals(FolioCaptureEffectStyle.Elegant, selected) }
        compose.onNodeWithText("Efeitos mais sutis e confirmação compacta.").assertIsDisplayed()
    }

    private fun exercise(dark: Boolean, suffix: String) {
        var retried: String? = null
        var cancelled: String? = null
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).padding(20.dp).testTag("queue-preview")) {
                    FolioCaptureQueuePanel(2, listOf(
                        CaptureQueueSummary("failed", "https://example.com/article", "failed", 4, "browser_required"),
                        CaptureQueueSummary("pending", "Outro artigo", "downloading", 1),
                    ), true, 0, onToggle = {}, onPrevious = {}, onNext = {},
                        onRetry = { retried = it }, onCancel = { cancelled = it }, onAlertsChange = {})
                }
            }
        }
        compose.onNodeWithText("Avisos de falha").assertIsDisplayed()
        compose.onNodeWithText("Falha no salvamento").assertIsDisplayed()
        compose.onNodeWithText(captureFailureGuidance(CaptureFailureCode.BrowserRequired)).assertIsDisplayed()
        compose.onNodeWithText("Baixando artigo").assertIsDisplayed()
        val file = File("build/outputs/roborazzi/previews/capture-queue-$suffix.png").absoluteFile
        requireNotNull(file.parentFile).mkdirs()
        compose.onNodeWithTag("queue-preview").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        compose.onNodeWithText("Repetir").performClick()
        compose.runOnIdle { assertEquals("failed", retried) }
        compose.onAllNodesWithText("Cancelar")[1].performClick()
        compose.runOnIdle { assertEquals(null, cancelled) }
        compose.onNodeWithText("Descartar").performClick()
        compose.runOnIdle { assertEquals("pending", cancelled) }
    }
}
