package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.*
import com.felipeserver.nous_readitlater.sync.OfflineImageAvailability
import com.github.takahirom.roborazzi.*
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
class FolioArticleOfflineStatusTest {
    @get:Rule val compose = createComposeRule()

    @Test fun light() = exercise(false, "light")
    @Test fun dark() = exercise(true, "dark")

    private fun exercise(dark: Boolean, suffix: String) {
        val availability = mutableStateOf(OfflineImageAvailability(6, 3, true))
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceMotion = true, reduceTransparency = true) {
                Column(Modifier.fillMaxSize().background(FolioPalette.Canvas).padding(24.dp).testTag("offline-label-preview")) {
                    FolioOfflineImageLabel(availability.value)
                    FolioOfflineImageLabel(OfflineImageAvailability(2, 2, false))
                }
            }
        }
        compose.onNodeWithText("3 de 6 imagens elegíveis offline").assertIsDisplayed()
        compose.onNodeWithText("Recuperação de imagens na fila").assertIsDisplayed()
        compose.onNodeWithText("2 de 2 imagens elegíveis offline").assertIsDisplayed()
        val file = File("build/outputs/roborazzi/previews/reader-offline-$suffix.png").absoluteFile
        requireNotNull(file.parentFile).mkdirs()
        compose.onNodeWithTag("offline-label-preview").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        compose.runOnIdle { availability.value = OfflineImageAvailability(6, 6, false) }
        compose.onNodeWithText("6 de 6 imagens elegíveis offline").assertIsDisplayed()
        compose.onNodeWithText("Recuperação de imagens na fila").assertDoesNotExist()
        compose.runOnIdle { availability.value = OfflineImageAvailability(0, 0, false) }
        compose.onNodeWithText("0 de 0 imagens elegíveis offline").assertDoesNotExist()
    }
}
