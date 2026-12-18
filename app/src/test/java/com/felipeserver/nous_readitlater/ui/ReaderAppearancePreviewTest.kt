package com.felipeserver.nous_readitlater.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.*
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

    @Test
    fun typographySheetRendersAndAppliesPresetsInLightAndDark() {
        var darkTheme by mutableStateOf(false)
        var useSerif by mutableStateOf(true)
        var fontSize by mutableIntStateOf(17)
        var lineSpacing by mutableStateOf(ReaderLineSpacing.Comfortable)
        var theme by mutableStateOf(ReaderThemeChoice.System)

        compose.setContent {
            FolioTheme(darkTheme = darkTheme, reduceMotion = true) {
                Box(
                    Modifier.fillMaxSize()
                        .background(FolioPalette.Canvas)
                        .testTag("reader-appearance-preview"),
                ) {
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

        assertTypographySheetNodes()
        capture("reader-appearance-light")

        compose.onNodeWithTag("reader-font-sans", useUnmergedTree = true)
            .performScrollTo().performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(false, useSerif) }
        compose.onNodeWithTag("reader-font-serif", useUnmergedTree = true).assertIsNotSelected()
        compose.onNodeWithTag("reader-line-spacing-wide", useUnmergedTree = true)
            .performScrollTo().performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(ReaderLineSpacing.Wide, lineSpacing) }
        compose.onNodeWithTag("reader-font-serif", useUnmergedTree = true)
            .performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("reader-line-spacing-comfortable", useUnmergedTree = true)
            .performScrollTo().performClick().assertIsSelected()
        compose.runOnIdle {
            assertEquals(true, useSerif)
            assertEquals(ReaderLineSpacing.Comfortable, lineSpacing)
        }

        applyCompactAndSepiaPreset(
            useSerif = { useSerif },
            fontSize = { fontSize },
            lineSpacing = { lineSpacing },
            theme = { theme },
        )
        capture("reader-appearance-sepia-light")
        resetTypography(
            useSerif = { useSerif },
            fontSize = { fontSize },
            lineSpacing = { lineSpacing },
            theme = { theme },
        )

        compose.runOnIdle { darkTheme = true }
        compose.waitForIdle()
        assertTypographySheetNodes()
        capture("reader-appearance-dark")
        applyCompactAndSepiaPreset(
            useSerif = { useSerif },
            fontSize = { fontSize },
            lineSpacing = { lineSpacing },
            theme = { theme },
        )
        capture("reader-appearance-sepia-dark")
        resetTypography(
            useSerif = { useSerif },
            fontSize = { fontSize },
            lineSpacing = { lineSpacing },
            theme = { theme },
        )
    }

    @Test
    fun typographyChoicesRemainReachableAt320DpAnd200PercentFontScale() {
        compose.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(baseDensity.density, 2f)) {
                FolioTheme(darkTheme = false, reduceMotion = true) {
                    Box(
                        Modifier.width(320.dp).height(700.dp)
                            .background(FolioPalette.Canvas)
                            .testTag("reader-appearance-compact-200"),
                    ) {
                        ReaderTypographySheetContent(
                            useSerif = true,
                            fontSizeSp = 17,
                            lineSpacing = ReaderLineSpacing.Comfortable,
                            readerTheme = ReaderThemeChoice.System,
                            onTypographyChange = { _, _, _ -> },
                        )
                    }
                }
            }
        }

        compose.onNodeWithTag("reader-typography-sheet", useUnmergedTree = true).assertExists()
        capture("reader-appearance-320dp-200", "reader-appearance-compact-200")
        listOf(
            "reader-preset-editorial",
            "reader-preset-compact",
            "reader-preset-relaxed",
            "reader-theme-system",
            "reader-theme-sepia",
            "reader-font-serif",
            "reader-font-sans",
            "reader-line-spacing-compact",
            "reader-line-spacing-comfortable",
            "reader-line-spacing-wide",
        ).forEach { tag ->
            compose.onNodeWithTag(tag, useUnmergedTree = true)
                .performScrollTo()
                .assertIsDisplayed()
        }
    }

    @Test
    fun sepiaReaderContentAdaptsToLightAndDarkSystemThemes() {
        var darkTheme by mutableStateOf(false)

        compose.setContent {
            FolioTheme(darkTheme = darkTheme, reduceMotion = true) {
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

        assertSepiaPreview()
        capture("reader-sepia-content-light")
        compose.runOnIdle { darkTheme = true }
        compose.waitForIdle()
        assertSepiaPreview()
        capture("reader-sepia-content-dark")
    }

    private fun assertTypographySheetNodes() {
        compose.onNodeWithTag("reader-typography-sheet", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("reader-preset-editorial", useUnmergedTree = true)
            .assertExists()
            .assertIsSelected()
        compose.onNodeWithTag("reader-preset-compact", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("reader-theme-sepia", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("reader-font-serif", useUnmergedTree = true)
            .assertExists().assertIsSelected()
        compose.onNodeWithTag("reader-font-sans", useUnmergedTree = true)
            .assertExists().assertIsNotSelected()
        compose.onNodeWithTag("reader-line-spacing-comfortable", useUnmergedTree = true)
            .assertExists().assertIsSelected()
    }

    private fun applyCompactAndSepiaPreset(
        useSerif: () -> Boolean,
        fontSize: () -> Int,
        lineSpacing: () -> ReaderLineSpacing,
        theme: () -> ReaderThemeChoice,
    ) {
        compose.onNodeWithTag("reader-preset-compact", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
            .assertIsSelected()
        compose.runOnIdle {
            assertEquals(false, useSerif())
            assertEquals(16, fontSize())
            assertEquals(ReaderLineSpacing.Compact, lineSpacing())
        }
        compose.onNodeWithTag("reader-font-sans", useUnmergedTree = true).assertIsSelected()
        compose.onNodeWithTag("reader-line-spacing-compact", useUnmergedTree = true).assertIsSelected()
        compose.onNodeWithTag("reader-theme-sepia", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
            .assertIsSelected()
        compose.runOnIdle { assertEquals(ReaderThemeChoice.Sepia, theme()) }
    }

    private fun resetTypography(
        useSerif: () -> Boolean,
        fontSize: () -> Int,
        lineSpacing: () -> ReaderLineSpacing,
        theme: () -> ReaderThemeChoice,
    ) {
        compose.onNodeWithText("Redefinir", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        compose.runOnIdle {
            assertEquals(ReaderThemeChoice.System, theme())
            assertEquals(true, useSerif())
            assertEquals(17, fontSize())
            assertEquals(ReaderLineSpacing.Comfortable, lineSpacing())
        }
        compose.onNodeWithTag("reader-preset-editorial", useUnmergedTree = true).assertIsSelected()
    }

    private fun assertSepiaPreview() {
        compose.onNodeWithTag("reader-sepia-preview").assertExists()
        compose.onNodeWithText("Tokens alinhados").assertExists()
    }

    private fun capture(
        name: String,
        tag: String = if (name.startsWith("reader-sepia-content")) "reader-sepia-preview" else "reader-appearance-preview",
    ) {
        val file = File("build/outputs/roborazzi/previews/$name.png").absoluteFile
        file.parentFile.mkdirs()
        compose.onNodeWithTag(tag).captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }
}

