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

    @Test fun libraryDestinationLight() = exerciseLibraryDestination(false, "light")
    @Test fun libraryDestinationDark() = exerciseLibraryDestination(true, "dark")

    private fun exerciseLibraryDestination(dark: Boolean, suffix: String) {
        compose.setContent { MaterialLibraryDestinationPreview(dark) }
        compose.onNodeWithText("4 para ler", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Todos · 5", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("waitbutwhy.com · Tim Urban", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Não lido", useUnmergedTree = true).onFirst().assertExists()
        compose.onNodeWithText("Concluído", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Buscar artigos").assertExists()
        capture("library-destination-$suffix")
    }

    @Test fun notesEmptyStateLight() = exerciseNotesEmptyState(false, "light")
    @Test fun notesEmptyStateDark() = exerciseNotesEmptyState(true, "dark")
    @Test fun archiveEmptyStateLight() = exerciseArchiveEmptyState(false, "light")
    @Test fun archiveEmptyStateDark() = exerciseArchiveEmptyState(true, "dark")

    private fun exerciseNotesEmptyState(dark: Boolean, suffix: String) {
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("preview-root")) {
                    LibraryAnnotationsContent(
                        notes = emptyList(),
                        articles = listOf(article),
                        listState = rememberLazyListState(),
                        statusBarInset = 0.dp,
                        onOpen = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Suas notas começam com uma seleção").assertExists()
        compose.onNodeWithText("No leitor, selecione um trecho e escolha Nota para guardar uma passagem importante.").assertExists()
        capture("notes-empty-$suffix")
    }

    private fun exerciseArchiveEmptyState(dark: Boolean, suffix: String) {
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("preview-root")) {
                    ArchiveScreen(
                        listState = rememberLazyListState(),
                        articles = emptyList(),
                        repository = null,
                        statusBarInset = 0.dp,
                        onPreviewReady = {},
                        onOpenArticle = {},
                        onRestoreArticle = {},
                        onDeleteArticle = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Nenhum artigo arquivado").assertExists()
        compose.onNodeWithText("Artigos arquivados aparecerão aqui e poderão ser restaurados.").assertExists()
        capture("archive-empty-$suffix")
    }

    @Test fun annotationCardsLight() = exerciseAnnotationCards(false, "light")
    @Test fun annotationCardsDark() = exerciseAnnotationCards(true, "dark")

    private fun exerciseAnnotationCards(dark: Boolean, suffix: String) {
        val entries = mutableStateListOf(
            ReaderAnnotationEntity("sample", "a1", "Seeing vague edges and shapes and patterns of light and dark sure beats seeing nothing at all.", "", 12, 1),
            ReaderAnnotationEntity("sample", "a2", "Brain-machine interfaces connect us in new ways.", "Revisitar este argumento.", 35, 2),
        )
        var opened = 0
        var jumped = 0
        var deleting by mutableStateOf<ReaderAnnotationEntity?>(null)
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("preview-root")) {
                    FolioScene(
                        modifier = Modifier.fillMaxSize(),
                        background = {
                            Column(Modifier.fillMaxSize().padding(24.dp)) {
                                TextForPreview(article.title)
                                Spacer(Modifier.height(24.dp))
                                androidx.compose.material3.Text("Amostra do conteúdo do artigo.", color = FolioPalette.Ink)
                            }
                        },
                        content = {
                            FolioBottomSheet(onDismiss = {}, title = "Anotações", subtitle = article.title) {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("Todas", "Destaques", "Notas").forEachIndexed { index, label ->
                                            FolioChoice(index == 0, {}, Modifier.weight(1f)) {
                                                androidx.compose.material3.Text(label, color = FolioPalette.Ink)
                                            }
                                        }
                                    }
                                    androidx.compose.material3.Text("Toque para editar. Mantenha pressionado para ir ao trecho; deslize para excluir.",
                                        color = FolioPalette.Secondary, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                                    entries.forEach { note ->
                                        key(note.id) { FolioAnnotationCard(note, { opened++ }, { jumped++ }, { deleting = note }) }
                                    }
                                }
                            }
                            deleting?.let { note ->
                                FolioAnnotationDeleteDialog(onDismiss = { deleting = null }, onConfirm = {
                                    entries.remove(note); deleting = null
                                })
                            }
                        },
                    )
                }
            }
        }
        compose.onNodeWithText("Editar", substring = false).assertDoesNotExist()
        compose.onNodeWithText("Excluir", substring = false).assertDoesNotExist()
        capture("annotation-sheet-$suffix")
        val card = compose.onNodeWithTag("annotation-card-a1", useUnmergedTree = true)
        card.performTouchInput { click(center) }
        compose.runOnIdle { assertEquals(1, opened) }
        card.performTouchInput { longClick(center) }
        compose.runOnIdle { assertEquals(1, jumped) }
        card.performTouchInput { swipeLeft(startX = width * .95f, endX = width * .05f, durationMillis = 250) }
        compose.onNodeWithText("Excluir anotação?").assertExists()
        compose.runOnIdle { assertEquals(2, entries.size) }
        capture("annotation-delete-$suffix")
        compose.onNodeWithText("Cancelar").performClick()
        card.assertExists()
        card.performTouchInput { swipeLeft(startX = width * .95f, endX = width * .05f, durationMillis = 250) }
        compose.onNodeWithText("Excluir", substring = false).performClick()
        compose.runOnIdle { assertEquals(1, entries.size) }
        card.assertDoesNotExist()
    }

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
            FolioTheme(darkTheme = dark, reduceMotion = true) {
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
                                FolioBottomSheet(onDismiss = {}, title = "Índice", subtitle = article.title) {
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
        compose.onNodeWithText("Buscar nas anotações").assertExists()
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



