package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.FolioTheme
import com.felipeserver.nous_readitlater.ui.components.ReaderToolbarAction
import com.felipeserver.nous_readitlater.ui.components.ReaderToolbarActionGroup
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
class ReaderToolbarAccessibilityTest {
    @get:Rule val compose = createComposeRule()

    @Test fun groupedActionsExposeNamesAndKeyboardActivationAtDoubleFontScale() {
        val clicks = mutableStateOf(0)
        compose.setContent {
            FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    ReaderToolbarActionGroup(
                        modifier = Modifier.width(240.dp),
                        contentDescription = "Ações da biblioteca",
                        actions = listOf(
                            ReaderToolbarAction(
                                onClick = { clicks.value++ },
                                contentDescription = "Adicionar artigo",
                            ) { modifier, _ ->
                                Icon(Icons.Outlined.Search, contentDescription = null, modifier = modifier)
                            },
                            ReaderToolbarAction(
                                onClick = {},
                                contentDescription = "Ajustes",
                                enabled = false,
                            ) { modifier, _ ->
                                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = modifier)
                            },
                        ),
                    )
                }
            }
        }

        compose.onNodeWithContentDescription("Ações da biblioteca").assertExists()
        val add = compose.onNodeWithContentDescription("Adicionar artigo")
        add.assertIsDisplayed().assertHasClickAction().assertIsEnabled()
        var focusRequestAccepted = false
        add.performSemanticsAction(SemanticsActions.RequestFocus) { action ->
            focusRequestAccepted = action()
        }
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(focusRequestAccepted) }
        add.assertIsFocused()
        add.performKeyInput { pressKey(Key.Enter) }
        compose.runOnIdle { assertEquals(1, clicks.value) }
        add.performKeyInput { pressKey(Key.Spacebar) }
        compose.runOnIdle { assertEquals(2, clicks.value) }

        compose.onNodeWithContentDescription("Ajustes")
            .assertIsDisplayed().assertIsNotEnabled()
    }
}
