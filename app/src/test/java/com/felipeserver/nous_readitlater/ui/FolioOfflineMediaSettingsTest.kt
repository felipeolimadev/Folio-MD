package com.felipeserver.nous_readitlater.ui

import android.app.Application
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
import com.felipeserver.nous_readitlater.sync.OfflineMediaSummary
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
class FolioOfflineMediaSettingsTest {
    @get:Rule val compose = createComposeRule()
    @Test fun light() = exercise(false, "light")
    @Test fun dark() = exercise(true, "dark")

    private fun exercise(dark: Boolean, suffix: String) {
        var retried: String? = null
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).padding(20.dp).testTag("media-preview")) {
                    FolioOfflineMediaPanel(1, 2,
                        listOf(OfflineMediaSummary("a", "Um artigo salvo para ler depois", 6, 3)),
                        true, 0, onToggle = {}, onPrevious = {}, onNext = {}, onRetry = { retried = it })
                }
            }
        }
        compose.onNodeWithText("3 de 6 imagens elegíveis disponíveis").assertIsDisplayed()
        compose.onNodeWithText("1 com mídia parcial · 2 na fila").assertIsDisplayed()
        val file = File("build/outputs/roborazzi/previews/offline-media-$suffix.png").absoluteFile
        requireNotNull(file.parentFile).mkdirs()
        compose.onNodeWithTag("media-preview").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        compose.onNodeWithText("Recuperar imagens").performClick()
        compose.runOnIdle { assertEquals("a", retried) }
    }
}
