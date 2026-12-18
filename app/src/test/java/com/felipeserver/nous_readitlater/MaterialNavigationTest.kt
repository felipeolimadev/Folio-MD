package com.felipeserver.nous_readitlater

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MaterialNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun primaryDestinationsRemainReachableAtDoubleFontScale() {
        val selected = mutableStateOf(ReaderScreen.Library)
        compose.setContent {
            FolioTheme(darkTheme = false, dynamicColor = false, reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    Box(Modifier.width(320.dp)) {
                        MainNavigationBar(
                            selected = selected.value,
                            onSelect = { selected.value = it },
                        )
                    }
                }
            }
        }

        compose.onNodeWithContentDescription("Biblioteca").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithContentDescription("Notas").assertIsDisplayed().assertIsNotSelected()
        compose.onNodeWithContentDescription("Arquivo").assertIsDisplayed().assertIsNotSelected()

        compose.onNodeWithContentDescription("Notas").performClick()
        compose.runOnIdle { assertEquals(ReaderScreen.Notes, selected.value) }
        compose.onNodeWithContentDescription("Notas").assertIsSelected()
        compose.onNodeWithContentDescription("Biblioteca").assertIsNotSelected()

        compose.onNodeWithContentDescription("Arquivo").performClick()
        compose.runOnIdle { assertEquals(ReaderScreen.Archive, selected.value) }
        compose.onNodeWithContentDescription("Arquivo").assertIsSelected()
    }
}
