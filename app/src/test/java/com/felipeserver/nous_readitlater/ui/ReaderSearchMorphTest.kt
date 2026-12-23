package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.FolioScene
import com.felipeserver.nous_readitlater.FolioTheme
import com.felipeserver.nous_readitlater.ReaderSearchMorphPreviewContent
import com.felipeserver.nous_readitlater.readerNavigationItems
import com.felipeserver.nous_readitlater.ui.components.ReaderFloatingNavigationBar
import com.felipeserver.nous_readitlater.ui.components.ReaderNavigationSearchLabels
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
class ReaderSearchMorphTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lightFrames() = captureFrames(false, "light")
    @Test fun darkFrames() = captureFrames(true, "dark")

    private fun captureFrames(dark: Boolean, suffix: String) {
        val frame = androidx.compose.runtime.mutableFloatStateOf(0f)
        compose.setContent {
            Box(Modifier.width(393.dp).height(560.dp).testTag("search-morph")) {
                ReaderSearchMorphPreviewContent(dark, frame.floatValue)
            }
        }
        listOf("collapsed" to 0f, "middle" to .5f, "expanded" to 1f).forEach { (name, value) ->
            compose.runOnIdle { frame.floatValue = value }
            val file = File("build/outputs/roborazzi/previews/search-morph-$name-$suffix.png").absoluteFile
            file.parentFile?.mkdirs()
            compose.onNodeWithTag("search-morph").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        }
    }

    @Test fun searchOpensOnceWithReducedMotion() {
        var opens = 0
        compose.setContent {
            FolioTheme(darkTheme = false, reduceMotion = true) {
                FolioScene(background = {}, content = {
                    ReaderFloatingNavigationBar(
                        items = readerNavigationItems, selectedId = "Library", compact = false,
                        query = "", searchExpanded = false,
                        searchLabels = ReaderNavigationSearchLabels("Buscar artigos", "Título, autor ou site", "Fechar", "Limpar", "Voltar"),
                        onSelect = {}, onQueryChange = {}, onSearchOpen = { opens++ },
                        onSearchClose = {}, onSearchCollapseToTabs = {},
                    )
                })
            }
        }
        compose.onNodeWithContentDescription("Buscar artigos").performClick()
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(1, opens) }
    }

    @Test fun searchOpensAfterExpansion() {
        var opens = 0
        compose.setContent {
            FolioTheme(darkTheme = true) {
                FolioScene(background = {}, content = {
                    ReaderFloatingNavigationBar(
                        items = readerNavigationItems, selectedId = "Library", compact = false,
                        query = "", searchExpanded = false,
                        searchLabels = ReaderNavigationSearchLabels("Buscar artigos", "Título, autor ou site", "Fechar", "Limpar", "Voltar"),
                        onSelect = {}, onQueryChange = {}, onSearchOpen = { opens++ },
                        onSearchClose = {}, onSearchCollapseToTabs = {},
                    )
                })
            }
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Buscar artigos").performClick()
        compose.runOnIdle { assertEquals(0, opens) }
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(1, opens) }
    }
}
