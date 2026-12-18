@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.felipeserver.nous_readitlater

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** Transitional call-site aliases. All values now resolve from Material semantic roles. */
internal object FolioPalette {
    val Canvas: Color @Composable get() = MaterialTheme.colorScheme.background
    val Surface: Color @Composable get() = MaterialTheme.colorScheme.surface
    val Muted: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
    val Ink: Color @Composable get() = MaterialTheme.colorScheme.onSurface
    val Secondary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Tertiary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Olive: Color @Composable get() = MaterialTheme.colorScheme.primary
    val OliveSoft: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
    val Clay: Color @Composable get() = MaterialTheme.colorScheme.error
    val Border: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
    val Offline: Color @Composable get() = MaterialTheme.colorScheme.onTertiaryContainer
    val OfflineSoft: Color @Composable get() = MaterialTheme.colorScheme.tertiaryContainer
    val ContainerHigh: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
}

/** Deterministic fallback palette; Android dynamic color takes precedence on supported devices. */
internal val FolioLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF4555A5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E3FF),
    onPrimaryContainer = Color(0xFF111A50),
    inversePrimary = Color(0xFFC1C5FF),
    secondary = Color(0xFF635B78),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9DFF8),
    onSecondaryContainer = Color(0xFF211A32),
    tertiary = Color(0xFF77536D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD7F2),
    onTertiaryContainer = Color(0xFF2E1027),
    background = Color(0xFFF9F7FF),
    onBackground = Color(0xFF1B1B23),
    surface = Color(0xFFFCF9FF),
    onSurface = Color(0xFF1B1B23),
    surfaceVariant = Color(0xFFE4E1EC),
    onSurfaceVariant = Color(0xFF454653),
    surfaceTint = Color(0xFF4555A5),
    inverseSurface = Color(0xFF303038),
    inverseOnSurface = Color(0xFFF2F0F7),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF777680),
    outlineVariant = Color(0xFFC7C5D0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFCF9FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFEFEDF5),
    surfaceContainerHigh = Color(0xFFE9E7EF),
    surfaceContainerHighest = Color(0xFFE3E1E9),
    surfaceDim = Color(0xFFD8D7DF),
)

internal val FolioDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFC2C4FF),
    onPrimary = Color(0xFF252969),
    primaryContainer = Color(0xFF3B3F80),
    onPrimaryContainer = Color(0xFFE2E1FF),
    inversePrimary = Color(0xFF4555A5),
    secondary = Color(0xFFC9C2DD),
    onSecondary = Color(0xFF302B43),
    secondaryContainer = Color(0xFF464158),
    onSecondaryContainer = Color(0xFFE9DFF8),
    tertiary = Color(0xFFF0BDE1),
    onTertiary = Color(0xFF43273F),
    tertiaryContainer = Color(0xFF5D3B56),
    onTertiaryContainer = Color(0xFFFFD7F2),
    background = Color(0xFF12131B),
    onBackground = Color(0xFFE5E1EA),
    surface = Color(0xFF12131B),
    onSurface = Color(0xFFE5E1EA),
    surfaceVariant = Color(0xFF454653),
    onSurfaceVariant = Color(0xFFC7C5D0),
    surfaceTint = Color(0xFFC2C4FF),
    inverseSurface = Color(0xFFE5E1EA),
    inverseOnSurface = Color(0xFF303038),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF91909A),
    outlineVariant = Color(0xFF45444E),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF393943),
    surfaceContainerLowest = Color(0xFF0D0E16),
    surfaceContainerLow = Color(0xFF1B1B24),
    surfaceContainer = Color(0xFF20212B),
    surfaceContainerHigh = Color(0xFF2A2B35),
    surfaceContainerHighest = Color(0xFF353640),
    surfaceDim = Color(0xFF12131B),
)

// Temporary no-op values retained only for legacy function signatures during screen migration.
internal const val FolioRefractionPercent = 0
internal const val FolioReadabilityPercent = 100

internal val LocalReduceMotion = staticCompositionLocalOf { false }
// Kept true while older screen call sites are migrated; no transparency effect is rendered.
internal val LocalReduceTransparency = staticCompositionLocalOf { true }

internal val ReaderHeadingFont = FontFamily.SansSerif
internal val ReaderSansFont = FontFamily.SansSerif
internal val ReaderSerifFont = FontFamily.Serif

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun FolioTheme(
    darkTheme: Boolean,
    reduceTransparency: Boolean = true,
    reduceMotion: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !inspection ->
            if (darkTheme) androidx.compose.material3.dynamicDarkColorScheme(context)
            else androidx.compose.material3.dynamicLightColorScheme(context)
        darkTheme -> FolioDarkColorScheme
        else -> FolioLightColorScheme
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        typography = Typography(),
        shapes = Shapes(),
        motionScheme = if (reduceMotion) androidx.compose.material3.MotionScheme.standard()
        else androidx.compose.material3.MotionScheme.expressive(),
    ) {
        CompositionLocalProvider(
            LocalReduceMotion provides reduceMotion,
            LocalReduceTransparency provides true,
            content = content,
        )
    }
}

@Composable
internal fun FolioScene(
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.background(MaterialTheme.colorScheme.background)) {
        background()
        content()
    }
}

@Composable
internal fun FolioMaterialSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = { Box { content() } },
    )
}

@Composable
internal fun FolioSettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
internal fun FolioChoice(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) { content() } },
        modifier = modifier.heightIn(min = 48.dp),
    )
}

@Composable
internal fun FolioPrimaryAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shapes = ButtonDefaults.shapesFor(48.dp),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
    ) { content() }
}

@Composable
internal fun FolioSecondaryAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shapes = ButtonDefaults.shapesFor(48.dp),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
    ) { content() }
}
