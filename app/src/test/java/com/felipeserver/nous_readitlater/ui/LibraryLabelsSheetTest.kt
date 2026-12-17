package com.felipeserver.nous_readitlater.ui

import android.app.Application
import java.io.File
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.felipeserver.nous_readitlater.*
import com.felipeserver.nous_readitlater.data.FolioCollectionEntity
import com.felipeserver.nous_readitlater.data.FolioTagEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LibraryLabelsSheetTest {
    @get:Rule val compose = createComposeRule()

    private val collections = listOf(
        FolioCollectionEntity("collection-1", "Leituras", "leituras", 1L),
        FolioCollectionEntity("collection-2", "Pesquisa", "pesquisa", 2L),
    )
    private val tags = listOf(FolioTagEntity("tag-1", "Trabalho", "trabalho", 1L))

    @Test fun filterSheetCombinesReadingStatusCollectionsAndTags() {
        var filter = ReadingFilter.All
        var selectedCollections = setOf("collection-1")
        var selectedTags = emptySet<String>()
        var manageRequested = false

        compose.setContent {
            FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
                LibraryFilterSheetContent(
                    articles = emptyList(),
                    filter = filter,
                    collections = collections,
                    tags = tags,
                    selectedCollectionIds = selectedCollections,
                    selectedTagIds = selectedTags,
                    onFilterChange = { filter = it },
                    onCollectionToggle = { id, checked ->
                        selectedCollections = if (checked) selectedCollections + id else selectedCollections - id
                    },
                    onTagToggle = { id, checked ->
                        selectedTags = if (checked) selectedTags + id else selectedTags - id
                    },
                    onClear = {
                        filter = ReadingFilter.All
                        selectedCollections = emptySet()
                        selectedTags = emptySet()
                    },
                    onManage = { manageRequested = true },
                )
            }
        }
        capture("library-filter-sheet-light", "library-filter-sheet")

        compose.onNodeWithTag("library-filter-status-unread").performClick()
        compose.runOnIdle { assertEquals(ReadingFilter.Unread, filter) }

        compose.onNodeWithTag("library-filter-collection-collection-2").performClick()
        compose.onNodeWithTag("library-filter-tag-tag-1").performClick()
        compose.runOnIdle {
            assertEquals(setOf("collection-1", "collection-2"), selectedCollections)
            assertEquals(setOf("tag-1"), selectedTags)
        }

        compose.onNodeWithText("Gerenciar coleções e tags").performClick()
        compose.runOnIdle { assertTrue(manageRequested) }

        compose.onNodeWithText("Limpar filtros").performClick()
        compose.runOnIdle {
            assertEquals(ReadingFilter.All, filter)
            assertTrue(selectedCollections.isEmpty())
            assertTrue(selectedTags.isEmpty())
        }
    }

    @Test fun filterSheetDarkPreview() {
        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                LibraryFilterSheetContent(
                    articles = emptyList(),
                    filter = ReadingFilter.Unread,
                    collections = collections,
                    tags = tags,
                    selectedCollectionIds = setOf("collection-1"),
                    selectedTagIds = setOf("tag-1"),
                    onFilterChange = {},
                    onCollectionToggle = { _, _ -> },
                    onTagToggle = { _, _ -> },
                    onClear = {},
                    onManage = {},
                )
            }
        }
        capture("library-filter-sheet-dark", "library-filter-sheet")
    }

    @Test fun labelManagerDarkPreview() {
        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                LibraryLabelManagerSheetContent(
                    articleId = "article-1",
                    collections = collections,
                    tags = tags,
                    assignedCollectionIds = setOf("collection-1"),
                    assignedTagIds = setOf("tag-1"),
                    errorMessage = null,
                    onClearError = {},
                    onToggleCollection = { _, _ -> },
                    onToggleTag = { _, _ -> },
                    onCreateCollection = {},
                    onRenameCollection = { _, _ -> },
                    onDeleteCollection = {},
                    onCreateTag = {},
                    onRenameTag = { _, _ -> },
                    onDeleteTag = {},
                )
            }
        }
        capture("library-label-manager-dark", "library-label-manager-sheet")
    }

    @Test fun articleManagerAssignsAndCreatesCollectionsAndTags() {
        val assignedCollections = mutableStateOf(setOf("collection-1"))
        val assignedTags = mutableStateOf(emptySet<String>())
        var createdCollection: String? = null
        var createdTag: String? = null
        var renamedCollection: Pair<String, String>? = null

        compose.setContent {
            FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
                LibraryLabelManagerSheetContent(
                    articleId = "article-1",
                    collections = collections,
                    tags = tags,
                    assignedCollectionIds = assignedCollections.value,
                    assignedTagIds = assignedTags.value,
                    errorMessage = null,
                    onClearError = {},
                    onToggleCollection = { id, checked ->
                        assignedCollections.value = if (checked) assignedCollections.value + id else assignedCollections.value - id
                    },
                    onToggleTag = { id, checked ->
                        assignedTags.value = if (checked) assignedTags.value + id else assignedTags.value - id
                    },
                    onCreateCollection = { createdCollection = it },
                    onRenameCollection = { id, name -> renamedCollection = id to name },
                    onDeleteCollection = {},
                    onCreateTag = { createdTag = it },
                    onRenameTag = { _, _ -> },
                    onDeleteTag = {},
                )
            }
        }
        capture("library-label-manager-light", "library-label-manager-sheet")

        val collectionRow = compose.onNodeWithTag("library-manager-collection-collection-2")
        collectionRow.assertHasClickAction().assertIsOff()
        collectionRow.performClick()
        compose.runOnIdle { assertEquals(setOf("collection-1", "collection-2"), assignedCollections.value) }
        collectionRow.assertIsOn()

        compose.onNodeWithTag("library-manager-tags").performClick()
        val tagRow = compose.onNodeWithTag("library-manager-tag-tag-1")
        tagRow.assertHasClickAction().assertIsOff()
        tagRow.performClick()
        compose.runOnIdle { assertEquals(setOf("tag-1"), assignedTags.value) }
        tagRow.assertIsOn()

        compose.onNodeWithText("Nova tag").performTextInput("Leitura posterior")
        compose.onNodeWithText("Criar").performClick()
        compose.runOnIdle { assertEquals("Leitura posterior", createdTag) }

        compose.onNodeWithTag("library-manager-collections").performClick()
        compose.onNodeWithContentDescription("Excluir Leituras").performClick()
        compose.onNodeWithText("Excluir coleção?").assertIsDisplayed()
        val dialogFile = File("build/outputs/roborazzi/previews/library-label-delete-confirm-light.png").absoluteFile
        dialogFile.parentFile.mkdirs()
        compose.onRoot().captureRoboImage(dialogFile, RoborazziOptions(taskType = RoborazziTaskType.Record))
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("Excluir coleção?").assertDoesNotExist()

        compose.onNodeWithText("Nova coleção").performTextInput("Pessoal")
        compose.onNodeWithText("Criar").performClick()
        compose.runOnIdle { assertEquals("Pessoal", createdCollection) }

        compose.onNodeWithContentDescription("Renomear Leituras").performClick()
        compose.onNodeWithText("Leituras").performTextReplacement("Leituras de trabalho")
        compose.onNodeWithText("Salvar").performClick()
        compose.runOnIdle {
            assertEquals("collection-1", renamedCollection?.first)
            assertEquals("Leituras de trabalho", renamedCollection?.second)
        }
    }

    private fun capture(name: String, tag: String) {
        val file = File("build/outputs/roborazzi/previews/$name.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag(tag, useUnmergedTree = true)
            .captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }
}
