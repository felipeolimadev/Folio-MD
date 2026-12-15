package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.*
import com.felipeserver.nous_readitlater.data.ReaderAnnotationEntity
import com.nous.designsystem.ui.glass.GlassSheet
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
class FolioReaderDestinationPreviewTest {
    @get:Rule val compose = createComposeRule()

    private val article = Article("sample", "Neuralink and the Brain’s Magical Future", "Folio", "", 189)
    private val navigation = ReaderNavigationContent(
        headings = listOf(ReaderHeading(12, 1, "Part 1: The Human Colossus"), ReaderHeading(35, 1, "Part 2: The Brain"),
            ReaderHeading(64, 2, "Part 2A: A detail"), ReaderHeading(98, 1, "Part 3: Brain-Machine Interfaces")),
        blocks = listOf(ReaderTextBlock(12, "The brain and its many connections."), ReaderTextBlock(35, "A brain can learn.")),
    )

    @Test fun light() = exercise(false, "light")
    @Test fun dark() = exercise(true, "dark")

    // New candidate previews are output artifacts, never replacements for existing goldens.
    private fun capture(name: String) {
        val file = File("build/outputs/roborazzi/previews/$name.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag("preview-root").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }

    private fun exercise(dark: Boolean, suffix: String) {
        var destination by mutableStateOf("notes")
        var selected by mutableStateOf(ReaderScreen.Library)
        var jump = -1
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("preview-root")) {
                    when (destination) {
                        "notes" -> {
                            LibraryAnnotationsContent(
                                listOf(ReaderAnnotationEntity("sample", "a1", "A thought worth saving.", "Minha anotação.", 12, 123L)),
                                listOf(article), rememberLazyListState(), 0.dp, onOpen = {},
                            )
                            ReaderFloatingToolbar(selected, 0.dp, onSelect = { selected = it },
                                modifier = Modifier.align(Alignment.BottomCenter))
                        }
                        "index" -> FolioScene(
                            modifier = Modifier.fillMaxSize(),
                            background = {
                                Column(Modifier.fillMaxSize().padding(24.dp)) {
                                    TextForPreview(article.title)
                                    Spacer(Modifier.height(24.dp))
                                    androidx.compose.material3.Text("Amostra do conteúdo do artigo.", color = FolioPalette.Ink)
                                }
                            },
                            content = {
                                GlassSheet(onDismiss = {}, title = "Índice", subtitle = article.title) {
                                    ReaderIndexContent(navigation, 35) { jump = it }
                                }
                            },
                        )
                        else -> ReaderArticleSearchScreen(article.title, navigation,
                            remember { ReaderSearchSession().apply { query = "brain" } },
                            onJump = { item, _, _ -> jump = item }, onDismiss = {}, requestKeyboard = false)
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Notas").performClick()
        compose.runOnIdle { assertEquals(ReaderScreen.Notes, selected) }
        compose.onNodeWithText("Anotações").assertExists()
        capture("notes-$suffix")
        compose.runOnIdle { destination = "index" }
        compose.onNodeWithText("Part 2: The Brain").performClick()
        compose.runOnIdle { assertEquals(35, jump) }
        capture("index-$suffix")
        compose.runOnIdle { destination = "search" }
        compose.waitUntil(timeoutMillis = 5000) { compose.onAllNodesWithText("1 / 2").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Próxima ocorrência").performClick()
        compose.onNodeWithText("2 / 2").assertExists()
        capture("search-$suffix")
        compose.onNodeWithText("Ir", substring = false).performClick()
        compose.runOnIdle { assertEquals(35, jump) }
    }
}

@Composable
private fun TextForPreview(text: String) {
    androidx.compose.material3.Text(text, style = androidx.compose.material3.MaterialTheme.typography.headlineLarge, color = FolioPalette.Ink)
}
