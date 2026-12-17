package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.*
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
class ReaderAppearancePreviewTest {
    @get:Rule val compose = createComposeRule()

    @Test fun typographySheetRendersAndAppliesPresetsInLightAndDark() {
        exerciseSheet(false, "light")
        exerciseSheet(true, "dark")
    }

    @Test fun sepiaReaderContentAdaptsToLightAndDarkSystemThemes() {
        exerciseSepiaContent(false, "light")
        exerciseSepiaContent(true, "dark")
    }

    private fun exerciseSepiaContent(dark: Boolean, suffix: String) {
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = true) {
                ReaderContentTheme(ReaderThemeChoice.Sepia) {
                    Box(
                        Modifier.fillMaxSize()
                            .background(FolioPalette.Canvas)
                            .testTag("reader-sepia-preview"),
                    ) {
                        val paletteAligned = FolioPalette.Canvas == MaterialTheme.colorScheme.background &&
                            FolioPalette.Ink == MaterialTheme.colorScheme.onSurface &&
                            FolioPalette.Secondary == MaterialTheme.colorScheme.onSurfaceVariant
                        Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                if (paletteAligned) "Tokens alinhados" else "Tokens divergentes",
                                modifier = Modifier.testTag("reader-sepia-token-alignment"),
                                style = MaterialTheme.typography.labelSmall,
                                color = FolioPalette.Secondary,
                            )
                            Text(
                                "Uma leitura mais tranquila",
                                style = MaterialTheme.typography.headlineMedium,
                                color = FolioPalette.Ink,
                            )
                            Text(
                                "O conteúdo mantém contraste confortável em uma superfície quente, sem alterar o tema global do aplicativo.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = FolioPalette.Secondary,
                            )
                        }
                    }
                }
            }
        }

        compose.onNodeWithTag("reader-sepia-preview").assertExists()
        compose.onNodeWithText("Tokens alinhados").assertExists()
        capture("reader-sepia-content-$suffix")
    }

    private fun exerciseSheet(dark: Boolean, suffix: String) {
        var useSerif by mutableStateOf(true)
        var fontSize by mutableIntStateOf(17)
        var lineSpacing by mutableStateOf(ReaderLineSpacing.Comfortable)
        var theme by mutableStateOf(ReaderThemeChoice.System)

        compose.setContent {
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = true) {
                Box(
                    Modifier.fillMaxSize()
                        .background(FolioPalette.Canvas)
                        .testTag("reader-appearance-preview"),
                ) {
                    GlassSheet(onDismiss = {}) {
                        ReaderTypographySheetContent(
                            useSerif = useSerif,
                            fontSizeSp = fontSize,
                            lineSpacing = lineSpacing,
                            readerTheme = theme,
                            onTypographyChange = { serif, size, spacing ->
                                useSerif = serif
                                fontSize = size
                                lineSpacing = spacing
                            },
                            onReaderThemeChange = { theme = it },
                        )
                    }
                }
            }
        }

        compose.onNodeWithTag("reader-preset-editorial").assertExists().assertIsSelected()
        compose.onNodeWithTag("reader-preset-compact").assertExists()
        compose.onNodeWithTag("reader-theme-sepia").assertExists()
        capture("reader-appearance-$suffix")

        compose.onNodeWithTag("reader-preset-compact").performScrollTo().performClick().assertIsSelected()
        compose.runOnIdle {
            assertEquals(false, useSerif)
            assertEquals(16, fontSize)
            assertEquals(ReaderLineSpacing.Compact, lineSpacing)
        }

        compose.onNodeWithTag("reader-theme-sepia").performScrollTo().performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(ReaderThemeChoice.Sepia, theme) }
        capture("reader-appearance-sepia-$suffix")

        compose.onNodeWithText("Redefinir").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(ReaderThemeChoice.System, theme)
            assertEquals(true, useSerif)
            assertEquals(17, fontSize)
            assertEquals(ReaderLineSpacing.Comfortable, lineSpacing)
        }
        compose.onNodeWithTag("reader-preset-editorial").assertIsSelected()
    }

    private fun capture(name: String) {
        val file = File("build/outputs/roborazzi/previews/$name.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag(
            if (name.startsWith("reader-sepia-content")) "reader-sepia-preview" else "reader-appearance-preview",
        ).captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }
}
