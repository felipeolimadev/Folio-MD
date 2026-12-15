package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.felipeserver.nous_readitlater.*
import com.kyant.backdrop.GlassExperiments
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FolioPerformanceLabTest {
    @get:Rule val compose = createComposeRule()

    @Test fun startStopExportAndLockExperiments() {
        var exported = 0
        compose.setContent {
            var recording by remember { mutableStateOf(false) }
            var ready by remember { mutableStateOf(false) }
            var trace by remember { mutableStateOf(false) }
            var experiments by remember { mutableStateOf(GlassExperiments()) }
            FolioTheme(darkTheme = false, reduceTransparency = true) {
                PerformanceLabControls(recording, ready, "Não solicitado", experiments, trace, false, null,
                    { experiments = it }, { trace = it },
                    { recording = true; ready = false }, { recording = false; ready = true }, { exported++ })
            }
        }
        compose.onNodeWithText("Iniciar gravação").performClick()
        compose.onNodeWithText("Encerrar gravação").assertExists()
        compose.onAllNodes(isToggleable()).fetchSemanticsNodes().forEachIndexed { index, _ ->
            compose.onAllNodes(isToggleable())[index].assertIsNotEnabled()
        }
        compose.onNodeWithText("Encerrar gravação").performClick()
        compose.onNodeWithText("Exportar diagnóstico").performClick()
        compose.runOnIdle { assertEquals(1, exported) }
    }
}
