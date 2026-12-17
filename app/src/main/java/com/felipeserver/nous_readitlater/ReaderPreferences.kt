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

internal fun readerFolioTokens(
    theme: ReaderThemeChoice,
    base: FolioColorTokens,
): FolioColorTokens {
    if (theme == ReaderThemeChoice.System) return base
    return if (base.canvas.luminance() < 0.5f) {
        base.copy(
            canvas = Color(0xFF2B241C),
            surface = Color(0xFF352B20),
            muted = Color(0xFF473A2A),
            ink = Color(0xFFF0E4CE),
            secondary = Color(0xFFD6C5A8),
            tertiary = Color(0xFFB9A58A),
            olive = Color(0xFFD4B38B),
            oliveSoft = Color(0xFF594632),
            clay = Color(0xFFD49A79),
            border = Color(0xFF806C52),
            glassVeil = Color(0xFF473A2A).copy(alpha = .58f),
            glassVeilDense = Color(0xFF473A2A).copy(alpha = .80f),
            glassHighlightTop = Color.White.copy(alpha = .20f),
            glassHighlightBottom = Color(0xFF806C52).copy(alpha = .78f),
            glassInnerTop = Color.White.copy(alpha = .08f),
            glassShadow = Color.Black.copy(alpha = .34f),
            glassScrim = Color.Black.copy(alpha = .42f),
            glassAccent = Color(0xFF594632).copy(alpha = .40f),
        )
    } else {
        base.copy(
            canvas = Color(0xFFF1E6D2),
            surface = Color(0xFFF8EFDF),
            muted = Color(0xFFE6D8C1),
            ink = Color(0xFF332A20),
            secondary = Color(0xFF5D4E3C),
            tertiary = Color(0xFF705D47),
            olive = Color(0xFF765A3A),
            oliveSoft = Color(0xFFEADCC5),
            clay = Color(0xFF8B563B),
            border = Color(0xFFB5A388),
            glassVeil = Color(0xFFF8EFDF).copy(alpha = .68f),
            glassVeilDense = Color(0xFFF8EFDF).copy(alpha = .88f),
            glassHighlightTop = Color.White.copy(alpha = .84f),
            glassHighlightBottom = Color(0xFFB5A388).copy(alpha = .50f),
            glassInnerTop = Color.White.copy(alpha = .40f),
            glassShadow = Color.Black.copy(alpha = .10f),
            glassScrim = Color.Black.copy(alpha = .22f),
            glassAccent = Color(0xFFEADCC5).copy(alpha = .34f),
        )
    }
}

internal fun readerColorScheme(theme: ReaderThemeChoice, base: ColorScheme): ColorScheme {
    val baseTokens = if (base.background.luminance() < 0.5f) FolioDarkTokens else FolioLightTokens
    return readerColorScheme(theme, base, baseTokens)
}

internal fun readerColorScheme(
    theme: ReaderThemeChoice,
    base: ColorScheme,
    baseTokens: FolioColorTokens,
): ColorScheme {
    if (theme == ReaderThemeChoice.System) return base
    val tokens = readerFolioTokens(theme, baseTokens)
    val dark = base.background.luminance() < 0.5f
    val onAccent = if (dark) Color(0xFF2B241C) else Color(0xFFFFF8EE)
    val onTertiary = if (dark) Color(0xFF1F2B1F) else Color.White
    val opposite = if (dark) FolioLightTokens else FolioDarkTokens
    return base.copy(
        primary = tokens.olive,
        onPrimary = onAccent,
        primaryContainer = tokens.oliveSoft,
        onPrimaryContainer = tokens.ink,
        inversePrimary = opposite.olive,
        secondary = tokens.clay,
        onSecondary = onAccent,
        secondaryContainer = tokens.muted,
        onSecondaryContainer = tokens.ink,
        tertiary = tokens.offline,
        onTertiary = onTertiary,
        tertiaryContainer = tokens.offlineSoft,
        onTertiaryContainer = tokens.ink,
        background = tokens.canvas,
        onBackground = tokens.ink,
        surface = tokens.surface,
        onSurface = tokens.ink,
        surfaceVariant = tokens.muted,
        onSurfaceVariant = tokens.secondary,
        outline = tokens.border,
        outlineVariant = tokens.border.copy(alpha = .72f),
        surfaceTint = tokens.olive,
        surfaceContainerLowest = tokens.canvas,
        surfaceContainerLow = tokens.surface,
        surfaceContainer = tokens.surface,
        surfaceContainerHigh = tokens.muted,
        surfaceContainerHighest = tokens.muted,
        surfaceBright = tokens.surface,
        surfaceDim = tokens.canvas,
        inverseSurface = opposite.surface,
        inverseOnSurface = opposite.ink,
        error = tokens.error,
        onError = if (dark) Color(0xFF3A1714) else Color.White,
        errorContainer = tokens.errorSoft,
        onErrorContainer = tokens.error,
    )
}

@Composable
internal fun ReaderContentTheme(
    theme: ReaderThemeChoice,
    content: @Composable () -> Unit,
) {
    val baseColors = MaterialTheme.colorScheme
    val baseTypography = MaterialTheme.typography
    val baseShapes = MaterialTheme.shapes
    val baseTokens = LocalFolioTokens.current
    val readerTokens = readerFolioTokens(theme, baseTokens)
    val readerColors = readerColorScheme(theme, baseColors, baseTokens)
    CompositionLocalProvider(LocalFolioTokens provides readerTokens) {
        MaterialTheme(
            colorScheme = readerColors,
            typography = baseTypography,
            shapes = baseShapes,
            content = content,
        )
    }
}
