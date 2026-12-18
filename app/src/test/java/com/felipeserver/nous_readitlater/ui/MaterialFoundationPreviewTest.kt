@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.FolioDarkColorScheme
import com.felipeserver.nous_readitlater.FolioLightColorScheme
import com.felipeserver.nous_readitlater.FolioTheme
import com.felipeserver.nous_readitlater.ReaderThemeChoice
import com.felipeserver.nous_readitlater.readerColorScheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class MaterialFoundationPreviewTest {
    @get:Rule val compose = createComposeRule()

    @Test fun fallbackLightAndDarkSchemesKeepSemanticTextPairsAccessible() {
        assertSchemeContrast(FolioLightColorScheme, "light")
        assertSchemeContrast(FolioDarkColorScheme, "dark")
        assertEquals(Color(0xFF58664C), FolioLightColorScheme.primary)
        assertEquals(Color(0xFFB8C99F), FolioDarkColorScheme.primary)
        assertEquals(Color(0xFFF4F1E9), FolioLightColorScheme.background)
        assertEquals(Color(0xFF20231E), FolioDarkColorScheme.background)
        assertEquals(Color(0xFF292D26), FolioDarkColorScheme.surface)
        assertTrue(FolioLightColorScheme.primary != FolioLightColorScheme.secondary)
        assertTrue(FolioLightColorScheme.secondary != FolioLightColorScheme.tertiary)
        assertTrue(FolioDarkColorScheme.primary != FolioDarkColorScheme.secondary)
    }

    @Test fun sepiaReaderSchemeKeepsBodyAndActionContrastInBothSystemThemes() {
        listOf(FolioLightColorScheme, FolioDarkColorScheme).forEachIndexed { index, base ->
            val sepia = readerColorScheme(ReaderThemeChoice.Sepia, base)
            assertContrast(sepia.onSurface, sepia.surface, "sepia body $index")
            assertContrast(sepia.onSurfaceVariant, sepia.surfaceContainerHigh, "sepia secondary $index")
            assertContrast(sepia.onPrimary, sepia.primary, "sepia action $index")
            assertContrast(sepia.onPrimaryContainer, sepia.primaryContainer, "sepia selected $index")
        }
        assertEquals(FolioLightColorScheme, readerColorScheme(ReaderThemeChoice.System, FolioLightColorScheme))
    }

    @Test fun lightFoundationPreviewRendersStockExpressiveComponents() {
        compose.setContent { FoundationPreview(dark = false) }
        compose.onNodeWithTag("material-foundation-root").assertIsDisplayed()
        compose.onNodeWithText("Material 3 Expressive").assertIsDisplayed()
        compose.onNodeWithText("A biblioteca começa com clareza.").assertIsDisplayed()
        capture("material-foundation-light")
    }

    @Test fun darkFoundationPreviewRendersStockExpressiveComponents() {
        compose.setContent { FoundationPreview(dark = true) }
        compose.onNodeWithTag("material-foundation-root").assertIsDisplayed()
        compose.onNodeWithText("Material 3 Expressive").assertIsDisplayed()
        compose.onNodeWithText("A biblioteca começa com clareza.").assertIsDisplayed()
        capture("material-foundation-dark")
    }

    private fun assertSchemeContrast(scheme: androidx.compose.material3.ColorScheme, label: String) {
        assertContrast(scheme.onSurface, scheme.surface, "$label surface")
        assertContrast(scheme.onSurfaceVariant, scheme.surfaceContainerHigh, "$label secondary")
        assertContrast(scheme.onPrimary, scheme.primary, "$label primary")
        assertContrast(scheme.onPrimaryContainer, scheme.primaryContainer, "$label primary container")
        assertContrast(scheme.onSecondaryContainer, scheme.secondaryContainer, "$label secondary container")
        assertContrast(scheme.onTertiaryContainer, scheme.tertiaryContainer, "$label tertiary container")
        assertContrast(scheme.onError, scheme.error, "$label error")
        assertContrast(scheme.onErrorContainer, scheme.errorContainer, "$label error container")
    }

    private fun assertContrast(foreground: Color, background: Color, label: String) {
        val lighter = maxOf(foreground.luminance(), background.luminance())
        val darker = minOf(foreground.luminance(), background.luminance())
        val ratio = (lighter + 0.05f) / (darker + 0.05f)
        assertTrue("$label contrast was $ratio:1", ratio >= 4.5f)
    }

    private fun capture(name: String) {
        val file = File("build/outputs/roborazzi/previews/$name.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag("material-foundation-root")
            .captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }
}

@Composable
private fun FoundationPreview(dark: Boolean) {
    FolioTheme(darkTheme = dark, reduceMotion = true, dynamicColor = false) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                .padding(24.dp).testTag("material-foundation-root"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Material 3 Expressive", style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface)
            Text("A biblioteca começa com clareza.", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Uma ideia para guardar", style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface)
                    Text("Conteúdo primeiro. A interface acompanha sem competir pela atenção.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {}, shapes = androidx.compose.material3.ButtonDefaults.shapesFor(48.dp)) {
                    Text("Salvar artigo")
                }
                FilledTonalButton(onClick = {}) { Text("Mais tarde") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = true, onClick = {}, label = { Text("Selecionado") })
                FilterChip(selected = false, onClick = {}, label = { Text("Todos") })
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
                    MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
                    MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
                ).forEach { (container, content) ->
                    androidx.compose.foundation.layout.Box(
                        Modifier.weight(1f).height(56.dp).background(container, CircleShape).padding(8.dp),
                    ) {
                        Text("Aa", color = content, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
