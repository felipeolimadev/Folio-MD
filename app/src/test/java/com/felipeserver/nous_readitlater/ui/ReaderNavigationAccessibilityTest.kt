package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.key.Key
import com.felipeserver.nous_readitlater.FolioTheme
import com.felipeserver.nous_readitlater.ui.components.ReaderFloatingNavigationBar
import com.felipeserver.nous_readitlater.ui.components.ReaderNavigationItem
import com.felipeserver.nous_readitlater.ui.components.ReaderNavigationSearchLabels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReaderNavigationAccessibilityTest {
    @get:Rule val compose = createComposeRule()

    private val items = listOf(
        ReaderNavigationItem("library", "Biblioteca", Icons.Outlined.Search),
        ReaderNavigationItem("notes", "Notas", Icons.Outlined.Search),
        ReaderNavigationItem("index", "Índice", Icons.Outlined.Search),
    )
    private val labels = ReaderNavigationSearchLabels(
        search = "Buscar no artigo",
        placeholder = "Digite no artigo",
        close = "Fechar busca",
        clear = "Limpar busca",
        backToTabs = "Voltar às abas",
    )

    @Test fun tabsExposeLabelsSelectionAndActionsAtDoubleFontScale() {
        val selected = mutableStateOf("library")
        var opened = false
        compose.setContent {
            FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    Box(Modifier.width(320.dp).height(120.dp)) {
                        ReaderFloatingNavigationBar(
                            items = items,
                            selectedId = selected.value,
                            compact = false,
                            query = "",
                            searchExpanded = false,
                            searchLabels = labels,
                            onSelect = { selected.value = it },
                            onQueryChange = {},
                            onSearchOpen = { opened = true },
                            onSearchClose = {},
                            onSearchCollapseToTabs = {},
                            modifier = Modifier.fillMaxWidth(),
                            autoFocusSearch = false,
                            imeAlreadyConsumed = true,
                        )
                    }
                }
            }
        }

        compose.onNodeWithContentDescription("Biblioteca")
            .assertIsDisplayed().assertHasClickAction().assertIsSelected()
        compose.onNodeWithContentDescription("Notas")
            .assertIsDisplayed().assertHasClickAction().assertIsNotSelected()
        val search = compose.onNodeWithContentDescription("Buscar no artigo")
        search.assertIsDisplayed().assertHasClickAction()
        search.performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        search.assertIsFocused()
        search.performKeyInput { pressKey(Key.Enter) }
        compose.runOnIdle { assertTrue(opened) }

        compose.onNodeWithContentDescription("Notas").performClick()
        compose.runOnIdle { assertEquals("notes", selected.value) }
        compose.onNodeWithContentDescription("Notas").assertIsSelected()
        compose.onNodeWithContentDescription("Biblioteca").assertIsNotSelected()
    }

    @Test fun expandedSearchKeepsClearCloseAndBackActionsNamedAtDoubleFontScale() {
        val query = mutableStateOf("brain")
        val expanded = mutableStateOf(true)
        var closeCount = 0
        var backCount = 0
        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    Box(Modifier.width(320.dp).height(120.dp)) {
                        ReaderFloatingNavigationBar(
                            items = items,
                            selectedId = "library",
                            compact = false,
                            query = query.value,
                            searchExpanded = expanded.value,
                            searchLabels = labels,
                            onSelect = {},
                            onQueryChange = { query.value = it },
                            onSearchOpen = { expanded.value = true },
                            onSearchClose = { closeCount++; expanded.value = false },
                            onSearchCollapseToTabs = { backCount++; expanded.value = false },
                            modifier = Modifier.fillMaxWidth(),
                            autoFocusSearch = false,
                            imeAlreadyConsumed = true,
                        )
                    }
                }
            }
        }

        compose.onNodeWithContentDescription("Buscar no artigo").assertIsDisplayed()
        compose.onNodeWithContentDescription("Limpar busca")
            .assertIsDisplayed().assertHasClickAction().performClick()
        compose.runOnIdle { assertEquals("", query.value) }
        compose.onNodeWithContentDescription("Limpar busca").assertDoesNotExist()

        compose.onNodeWithContentDescription("Fechar busca")
            .assertIsDisplayed().assertHasClickAction().performClick()
        compose.runOnIdle {
            assertEquals(1, closeCount)
            assertTrue(!expanded.value)
        }

        compose.onNodeWithContentDescription("Buscar no artigo").performClick()
        compose.onNodeWithContentDescription("Voltar às abas")
            .assertIsDisplayed().assertHasClickAction().performClick()
        compose.runOnIdle {
            assertEquals(1, backCount)
            assertTrue(!expanded.value)
        }
    }
}
