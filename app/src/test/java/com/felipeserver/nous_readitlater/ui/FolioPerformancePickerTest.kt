package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.FolioPalette
import com.felipeserver.nous_readitlater.FolioPerformancePicker
import com.felipeserver.nous_readitlater.FolioTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.nous.designsystem.ui.glass.GlassPerformanceProfile
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FolioPerformancePickerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectsPerformanceAndCapturesBothStates() {
        compose.setContent {
            var selected by remember { mutableStateOf(GlassPerformanceProfile.Adaptive) }
            // No account, database, network, or device GPU. The app's accessible
            // reduced-transparency path is intentionally exercised.
            FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
                Box(Modifier.width(360.dp).background(FolioPalette.Canvas)
                    .testTag("performance-picker").padding(16.dp)) {
                    FolioPerformancePicker(selected, { selected = it }, reduceTransparency = true)
                }
            }
        }
        compose.onNodeWithText("Adaptativo").assertIsSelected()
        compose.onNodeWithTag("performance-picker").captureRoboImage("src/test/screenshots/performance-adaptive.png")
        compose.onNodeWithText("Desempenho").performClick().assertIsSelected()
        compose.onNodeWithTag("performance-picker").captureRoboImage("src/test/screenshots/performance-selected.png")
    }
}
