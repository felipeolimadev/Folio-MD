@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.felipeserver.nous_readitlater

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.GlassBackdrop
import io.github.itshedimisawi.vitro.LocalGlassDarkTheme
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.glassEffect
import io.github.itshedimisawi.vitro.rememberGlassBackdrop

/**
 * Product identity inherited from the original Folio palette.
 *
 * Material roles stay the single source of truth for components, but the brand
 * palette is stable and does not get replaced by the wallpaper's dynamic colors.
 */
internal object FolioPalette {
    val Canvas: Color @Composable get() = MaterialTheme.colorScheme.background
    val Surface: Color @Composable get() = MaterialTheme.colorScheme.surface
    val Muted: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
    val Ink: Color @Composable get() = MaterialTheme.colorScheme.onSurface
    val Secondary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Tertiary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Olive: Color @Composable get() = MaterialTheme.colorScheme.primary
    val OliveSoft: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
    val Clay: Color @Composable get() = MaterialTheme.colorScheme.secondary
    val Border: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
    val Offline: Color @Composable get() = MaterialTheme.colorScheme.tertiary
    val OfflineSoft: Color @Composable get() = MaterialTheme.colorScheme.tertiaryContainer
    val ContainerHigh: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
}

/**
 * Exact semantic palette restored from the original Folio product identity.
 * Source values: Design-System-NOUS@7e2c3b9ceb3eb380429f77a7656196e9f639495f,
 * preserved in Folio's historical FolioColorTokens implementation.
 */
internal val FolioLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF58664C),
    onPrimary = Color(0xFFFBF9F4),
    primaryContainer = Color(0xFFE4E8DB),
    onPrimaryContainer = Color(0xFF252922),
    inversePrimary = Color(0xFFB8C99F),
    secondary = Color(0xFF944E37),
    onSecondary = Color(0xFFFBF9F4),
    secondaryContainer = Color(0xFFECE9E0),
    onSecondaryContainer = Color(0xFF252922),
    tertiary = Color(0xFF536B53),
    onTertiary = Color(0xFFFBF9F4),
    tertiaryContainer = Color(0xFFE5EBE1),
    onTertiaryContainer = Color(0xFF252922),
    background = Color(0xFFF4F1E9),
    onBackground = Color(0xFF252922),
    surface = Color(0xFFFBF9F4),
    onSurface = Color(0xFF252922),
    surfaceVariant = Color(0xFFECE9E0),
    onSurfaceVariant = Color(0xFF64675F),
    surfaceTint = Color(0xFF58664C),
    inverseSurface = Color(0xFF292D26),
    inverseOnSurface = Color(0xFFF0EBDD),
    error = Color(0xFF922D24),
    onError = Color(0xFFFBF9F4),
    errorContainer = Color(0xFFFFE2DD),
    onErrorContainer = Color(0xFF922D24),
    outline = Color(0xFFDFDDD4),
    outlineVariant = Color(0xFFDFDDD4),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFBF9F4),
    surfaceContainerLowest = Color(0xFFF4F1E9),
    surfaceContainerLow = Color(0xFFFBF9F4),
    surfaceContainer = Color(0xFFFBF9F4),
    surfaceContainerHigh = Color(0xFFECE9E0),
    surfaceContainerHighest = Color(0xFFECE9E0),
    surfaceDim = Color(0xFFF4F1E9),
)

internal val FolioDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFB8C99F),
    onPrimary = Color(0xFF252922),
    primaryContainer = Color(0xFF3B4634),
    onPrimaryContainer = Color(0xFFF0EBDD),
    inversePrimary = Color(0xFF58664C),
    secondary = Color(0xFFE2A087),
    onSecondary = Color(0xFF252922),
    secondaryContainer = Color(0xFF32372F),
    onSecondaryContainer = Color(0xFFF0EBDD),
    tertiary = Color(0xFFB5CBAF),
    onTertiary = Color(0xFF252922),
    tertiaryContainer = Color(0xFF354238),
    onTertiaryContainer = Color(0xFFF0EBDD),
    background = Color(0xFF20231E),
    onBackground = Color(0xFFF0EBDD),
    surface = Color(0xFF292D26),
    onSurface = Color(0xFFF0EBDD),
    surfaceVariant = Color(0xFF32372F),
    onSurfaceVariant = Color(0xFFC1C2B7),
    surfaceTint = Color(0xFFB8C99F),
    inverseSurface = Color(0xFFFBF9F4),
    inverseOnSurface = Color(0xFF252922),
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF252922),
    errorContainer = Color(0xFF5A211C),
    onErrorContainer = Color(0xFFFFB4A9),
    outline = Color(0xFF484D43),
    outlineVariant = Color(0xFF484D43),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF292D26),
    surfaceContainerLowest = Color(0xFF20231E),
    surfaceContainerLow = Color(0xFF292D26),
    surfaceContainer = Color(0xFF292D26),
    surfaceContainerHigh = Color(0xFF32372F),
    surfaceContainerHighest = Color(0xFF32372F),
    surfaceDim = Color(0xFF20231E),
)

internal val LocalReduceMotion = staticCompositionLocalOf { false }
internal val LocalReduceTransparency = staticCompositionLocalOf { false }
internal val LocalFolioGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/**
 * Selective Vitro glass modifier for floating controls. Falls back cleanly to a
 * solid Material surface whenever no backdrop is scoped or transparency is reduced.
 */
@Composable
internal fun Modifier.folioGlassSurface(
    shape: CornerBasedShape = MaterialTheme.shapes.extraLarge,
    fallbackSurface: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    glass: Glass = Glass.Regular.tint(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)),
    interactive: Boolean = false,
    interactionSource: InteractionSource? = null,
): Modifier {
    val backdrop = LocalFolioGlassBackdrop.current
    val reduceTransparency = LocalReduceTransparency.current
    return if (backdrop != null && !reduceTransparency) {
        glassEffect(
            backdrop = backdrop,
            glass = if (interactive) glass.interactive() else glass,
            shape = shape,
            interactionSource = interactionSource,
        )
    } else {
        clip(shape).background(fallbackSurface.copy(alpha = 1f))
    }
}

internal val ReaderHeadingFont = FontFamily.SansSerif
internal val ReaderSansFont = FontFamily.SansSerif
internal val ReaderSerifFont = FontFamily.Serif

@Composable
internal fun FolioTheme(
    darkTheme: Boolean,
    reduceMotion: Boolean = false,
    dynamicColor: Boolean = false,
    reduceTransparency: Boolean = false,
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
            LocalReduceTransparency provides reduceTransparency,
            LocalGlassDarkTheme provides darkTheme,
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
    val backdrop = rememberGlassBackdrop()
    val useGlass = !LocalReduceTransparency.current
    Box(modifier.background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = if (useGlass) {
                Modifier.glassBackdrop(backdrop).background(MaterialTheme.colorScheme.background)
            } else {
                Modifier.background(MaterialTheme.colorScheme.background)
            },
            content = background,
        )
        CompositionLocalProvider(
            LocalFolioGlassBackdrop provides if (useGlass) backdrop else null,
        ) {
            Box(content = content)
        }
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
