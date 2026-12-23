package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.FolioScene
import com.felipeserver.nous_readitlater.FolioTheme
import com.felipeserver.nous_readitlater.ReaderMaterialAction
import com.felipeserver.nous_readitlater.ReaderMaterialActionsPreviewContent
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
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
@OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
class ReaderMaterialActionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lightPreview() = capturePreview(false, "light")
    @Test fun darkPreview() = capturePreview(true, "dark")

    private fun capturePreview(dark: Boolean, suffix: String) {
        compose.setContent {
            Box(Modifier.width(393.dp).height(140.dp).testTag("reader-glass-preview")) {
                ReaderMaterialActionsPreviewContent(dark)
            }
        }
        val file = File("build/outputs/roborazzi/previews/reader-actions-vitro-$suffix.png").absoluteFile
        file.parentFile?.mkdirs()
        compose.onNodeWithTag("reader-glass-preview").captureRoboImage(
            file, RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
    }

    @Test fun actionsRemainClickableWithReducedTransparency() {
        var clicks = 0
        compose.setContent {
            FolioTheme(darkTheme = false, reduceTransparency = true) {
                FolioScene(background = {}, content = {
                    ReaderMaterialAction("Voltar", useRealGlass = true, onClick = { clicks++ }) {
                        Text("‹")
                    }
                })
            }
        }
        compose.onNodeWithContentDescription("Voltar").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }
}
