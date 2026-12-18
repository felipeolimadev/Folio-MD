package com.felipeserver.nous_readitlater

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal enum class ReaderThemeChoice(val storedValue: String, val label: String) {
    System("system", "Sistema"),
    Sepia("sepia", "Sépia");

    companion object {
        fun fromStoredValue(value: String?): ReaderThemeChoice =
            entries.firstOrNull { it.storedValue == value } ?: System
    }
}

internal enum class ReaderTypographyPreset(
    val storedValue: String,
    val label: String,
    val useSerif: Boolean,
    val fontSizeSp: Int,
    val lineSpacing: ReaderLineSpacing,
) {
    Editorial("editorial", "Editorial", true, 17, ReaderLineSpacing.Comfortable),
    Compact("compact", "Compacto", false, 16, ReaderLineSpacing.Compact),
    Relaxed("relaxed", "Relaxado", true, 20, ReaderLineSpacing.Wide),
}

internal object ReaderThemeStore {
    private const val PREFERENCES = "nous_preferences"
    private const val KEY_READER_THEME = "reader_theme"

    fun read(context: Context): ReaderThemeChoice =
        ReaderThemeChoice.fromStoredValue(
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(KEY_READER_THEME, ReaderThemeChoice.System.storedValue),
        )

    fun save(context: Context, theme: ReaderThemeChoice) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_READER_THEME, theme.storedValue)
            .apply()
    }
}

internal fun readerColorScheme(theme: ReaderThemeChoice, base: ColorScheme): ColorScheme {
    if (theme == ReaderThemeChoice.System) return base
    val dark = base.background.luminance() < 0.5f
    return if (dark) {
        base.copy(
            primary = Color(0xFFE5C091),
            onPrimary = Color(0xFF3F2911),
            primaryContainer = Color(0xFF5A4227),
            onPrimaryContainer = Color(0xFFF7E1BF),
            inversePrimary = Color(0xFF79532C),
            secondary = Color(0xFFD8BEA3),
            onSecondary = Color(0xFF3A2B1C),
            secondaryContainer = Color(0xFF51402E),
            onSecondaryContainer = Color(0xFFF3DDC3),
            tertiary = Color(0xFFD0C69A),
            onTertiary = Color(0xFF353016),
            tertiaryContainer = Color(0xFF4B452C),
            onTertiaryContainer = Color(0xFFECE3BC),
            background = Color(0xFF211A14),
            onBackground = Color(0xFFEFE2CE),
            surface = Color(0xFF292118),
            onSurface = Color(0xFFEFE2CE),
            surfaceVariant = Color(0xFF514333),
            onSurfaceVariant = Color(0xFFD8C6AC),
            surfaceTint = Color(0xFFE5C091),
            outline = Color(0xFFA08E75),
            outlineVariant = Color(0xFF534635),
            surfaceBright = Color(0xFF4D3F2F),
            surfaceContainerLowest = Color(0xFF1A140F),
            surfaceContainerLow = Color(0xFF282017),
            surfaceContainer = Color(0xFF2D241A),
            surfaceContainerHigh = Color(0xFF382D21),
            surfaceContainerHighest = Color(0xFF423628),
            surfaceDim = Color(0xFF1D1711),
            inverseSurface = Color(0xFFEFE2CE),
            inverseOnSurface = Color(0xFF33291F),
        )
    } else {
        base.copy(
            primary = Color(0xFF79532C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF3DFC3),
            onPrimaryContainer = Color(0xFF2C1908),
            inversePrimary = Color(0xFFE3C39A),
            secondary = Color(0xFF735C45),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEFE0CD),
            onSecondaryContainer = Color(0xFF2C2115),
            tertiary = Color(0xFF655E3D),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFECE4C5),
            onTertiaryContainer = Color(0xFF211C05),
            background = Color(0xFFF8F0E3),
            onBackground = Color(0xFF2C241B),
            surface = Color(0xFFFFF8EB),
            onSurface = Color(0xFF2C241B),
            surfaceVariant = Color(0xFFEDE2D0),
            onSurfaceVariant = Color(0xFF504333),
            surfaceTint = Color(0xFF79532C),
            outline = Color(0xFF80705C),
            outlineVariant = Color(0xFFD1C3AE),
            surfaceBright = Color(0xFFFFF8EB),
            surfaceContainerLowest = Color(0xFFFFFBF3),
            surfaceContainerLow = Color(0xFFF5ECDD),
            surfaceContainer = Color(0xFFEFE4D2),
            surfaceContainerHigh = Color(0xFFE8DDCB),
            surfaceContainerHighest = Color(0xFFE2D7C5),
            surfaceDim = Color(0xFFDED3C0),
            inverseSurface = Color(0xFF33291E),
            inverseOnSurface = Color(0xFFF8EBDD),
        )
    }
}

@Composable
internal fun ReaderContentTheme(
    theme: ReaderThemeChoice,
    content: @Composable () -> Unit,
) {
    val baseColors = MaterialTheme.colorScheme
    val readerColors = readerColorScheme(theme, baseColors)
    val highlight = when (theme) {
        ReaderThemeChoice.System -> baseColors.tertiaryContainer
        ReaderThemeChoice.Sepia -> if (baseColors.background.luminance() < 0.5f) {
            Color(0xFF5A4527)
        } else {
            Color(0xFFF0D49B)
        }
    }
    CompositionLocalProvider(LocalReaderColorTokens provides ReaderColorTokens(highlightBackground = highlight)) {
        MaterialTheme(
            colorScheme = readerColors,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content,
        )
    }
}
