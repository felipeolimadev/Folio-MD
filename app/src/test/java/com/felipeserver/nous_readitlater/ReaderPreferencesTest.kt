package com.felipeserver.nous_readitlater

import android.app.Application
import android.content.Context
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ReaderPreferencesTest {
    @Test fun readerThemePersistsWithoutChangingTheGlobalAppTheme() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("nous_preferences", Context.MODE_PRIVATE)
        preferences.edit().clear().putString("theme", "dark").commit()

        assertEquals(ReaderThemeChoice.System, ReaderThemeStore.read(context))
        ReaderThemeStore.save(context, ReaderThemeChoice.Sepia)

        assertEquals(ReaderThemeChoice.Sepia, ReaderThemeStore.read(context))
        assertEquals("dark", preferences.getString("theme", null))
    }

    @Test fun unknownReaderThemeFallsBackToSystem() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("nous_preferences", Context.MODE_PRIVATE)
            .edit().putString("reader_theme", "unsupported").commit()

        assertEquals(ReaderThemeChoice.System, ReaderThemeStore.read(context))
    }

    @Test fun systemReaderThemeLeavesTheAppPaletteUntouched() {
        val base = darkColorScheme()
        assertEquals(base, readerColorScheme(ReaderThemeChoice.System, base))
    }

    @Test fun sepiaPaletteMaintainsAccessibleBodyTextContrast() {
        listOf(lightColorScheme(), darkColorScheme()).forEach { base ->
            val scheme = readerColorScheme(ReaderThemeChoice.Sepia, base)
            assertTrue(contrast(scheme.onSurface, scheme.surface) >= 4.5)
            assertTrue(contrast(scheme.onSurfaceVariant, scheme.surfaceVariant) >= 4.5)
            assertTrue(contrast(scheme.onPrimary, scheme.primary) >= 4.5)
            assertTrue(contrast(scheme.onSecondary, scheme.secondary) >= 4.5)
            assertTrue(contrast(scheme.onTertiary, scheme.tertiary) >= 4.5)
            assertTrue(contrast(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5)
            assertTrue(contrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5)
            assertTrue(contrast(scheme.onTertiaryContainer, scheme.tertiaryContainer) >= 4.5)
        }
    }

    @Test fun typographyPresetsStayWithinSupportedReaderBounds() {
        assertEquals(3, ReaderTypographyPreset.entries.map { it.storedValue }.distinct().size)
        assertTrue(ReaderTypographyPreset.entries.all { it.fontSizeSp in 14..22 })
        assertEquals(17, ReaderTypographyPreset.Editorial.fontSizeSp)
    }

    @Test fun sepiaReaderColorSchemeKeepsBodyAndSecondaryTextAccessible() {
        listOf(FolioLightColorScheme, FolioDarkColorScheme).forEach { base ->
            val scheme = readerColorScheme(ReaderThemeChoice.Sepia, base)
            assertTrue(contrast(scheme.onSurface, scheme.surface) >= 4.5)
            assertTrue(contrast(scheme.onSurfaceVariant, scheme.surfaceContainerHigh) >= 4.5)
        }
    }

    private fun contrast(foreground: Color, background: Color): Double {
        val first = luminance(foreground)
        val second = luminance(background)
        return (max(first, second) + 0.05) / (min(first, second) + 0.05)
    }

    private fun luminance(color: Color): Double {
        fun linear(component: Float): Double {
            val value = component.toDouble()
            return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }
}
