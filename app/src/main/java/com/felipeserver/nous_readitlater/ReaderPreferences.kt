package com.felipeserver.nous_readitlater

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
    Editorial("editorial", "Editorial", true, 18, ReaderLineSpacing.Comfortable),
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

internal fun readerColorScheme(theme: ReaderThemeChoice, base: ColorScheme): ColorScheme =
    when (theme) {
        ReaderThemeChoice.System -> base
        ReaderThemeChoice.Sepia -> if (base.background.luminance() < 0.5f) {
            // Keep contrast aligned with the system-bar icon style chosen by the app theme.
            base.copy(
                primary = Color(0xFFD4B38B),
                onPrimary = Color(0xFF2B241C),
                secondary = Color(0xFFC3A57E),
                onSecondary = Color(0xFF2B241C),
                background = Color(0xFF2B241C),
                onBackground = Color(0xFFF0E4CE),
                surface = Color(0xFF352B20),
                onSurface = Color(0xFFF0E4CE),
                surfaceVariant = Color(0xFF473A2A),
                onSurfaceVariant = Color(0xFFD6C5A8),
                outline = Color(0xFF806C52),
            )
        } else {
            base.copy(
                primary = Color(0xFF765A3A),
                onPrimary = Color(0xFFFFF8EE),
                secondary = Color(0xFF80694D),
                onSecondary = Color(0xFFFFF8EE),
                background = Color(0xFFF1E6D2),
                onBackground = Color(0xFF332A20),
                surface = Color(0xFFF8EFDF),
                onSurface = Color(0xFF332A20),
                surfaceVariant = Color(0xFFE6D8C1),
                onSurfaceVariant = Color(0xFF5D4E3C),
                outline = Color(0xFFB5A388),
            )
        }
    }

@Composable
internal fun ReaderContentTheme(
    theme: ReaderThemeChoice,
    content: @Composable () -> Unit,
) {
    val baseColors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shapes = MaterialTheme.shapes
    MaterialTheme(
        colorScheme = readerColorScheme(theme, baseColors),
        typography = typography,
        shapes = shapes,
        content = content,
    )
}
