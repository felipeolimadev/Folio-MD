@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.felipeserver.nous_readitlater

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

internal object FolioPalette {
    val Canvas: Color @Composable get() = LocalFolioTokens.current.canvas
    val Surface: Color @Composable get() = LocalFolioTokens.current.surface
    val Muted: Color @Composable get() = LocalFolioTokens.current.muted
    val Ink: Color @Composable get() = LocalFolioTokens.current.ink
    val Secondary: Color @Composable get() = LocalFolioTokens.current.secondary
    val Tertiary: Color @Composable get() = LocalFolioTokens.current.tertiary
    val Olive: Color @Composable get() = LocalFolioTokens.current.olive
    val OliveSoft: Color @Composable get() = LocalFolioTokens.current.oliveSoft
    val Clay: Color @Composable get() = LocalFolioTokens.current.clay
    val Border: Color @Composable get() = LocalFolioTokens.current.border
    val Offline: Color @Composable get() = LocalFolioTokens.current.offline
    val OfflineSoft: Color @Composable get() = LocalFolioTokens.current.offlineSoft
    val ContainerHigh: Color @Composable get() = LocalFolioTokens.current.glassVeilDense
}

internal val FolioFilterShape = RoundedCornerShape(16.dp)
internal val FolioToolbarShape = RoundedCornerShape(24.dp)
internal val FolioCardShape = RoundedCornerShape(24.dp)
internal val FolioMenuRadius = 16.dp
internal val FolioSheetRadius = 28.dp
internal val FolioDialogRadius = 28.dp
internal const val FolioRefractionPercent = 0
internal const val FolioReadabilityPercent = 100
internal val ReaderHeadingFont = FontFamily.SansSerif
internal val ReaderSansFont = FontFamily.SansSerif
internal val ReaderSerifFont = FontFamily.Serif
internal val LocalReduceMotion = staticCompositionLocalOf { false }
// All Material surfaces are opaque. Keep the old preference argument for reader previews.
internal val LocalReduceTransparency = staticCompositionLocalOf { true }

@Composable
internal fun FolioTheme(darkTheme: Boolean, reduceTransparency: Boolean = true,
    reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val scheme = if (Build.VERSION.SDK_INT >= 31 && !inspection) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) darkColorScheme() else lightColorScheme()
    val base = if (darkTheme) FolioDarkTokens else FolioLightTokens
    val semantic = base.copy(
        canvas = scheme.background, surface = scheme.surface, muted = scheme.surfaceContainerHigh,
        ink = scheme.onSurface, secondary = scheme.onSurfaceVariant, tertiary = scheme.outline,
        olive = scheme.primary, oliveSoft = scheme.primaryContainer,
        clay = scheme.error, border = scheme.outlineVariant,
        offline = scheme.tertiary, offlineSoft = scheme.tertiaryContainer,
        error = scheme.error, errorSoft = scheme.errorContainer,
        info = scheme.secondary, infoSoft = scheme.secondaryContainer,
        glassVeil = scheme.surface, glassVeilDense = scheme.surfaceContainerHigh,
        glassHighlightTop = Color.Transparent, glassHighlightBottom = Color.Transparent,
        glassInnerTop = Color.Transparent, glassShadow = Color.Transparent,
        glassScrim = scheme.scrim.copy(alpha = .32f), glassAccent = scheme.primaryContainer,
    )
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
    ) {
        CompositionLocalProvider(LocalFolioTokens provides semantic, LocalReduceMotion provides reduceMotion,
            LocalReduceTransparency provides true, content = content)
    }
}

@Composable
internal fun FolioScene(modifier: Modifier = Modifier, background: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit) {
    Box(modifier.background(MaterialTheme.colorScheme.background)) { background(); content() }
}

@Composable
internal fun FolioMaterialSurface(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.extraLarge,
    optical: Boolean = false, content: @Composable () -> Unit) {
    Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 2.dp) {
        Box { content() }
    }
}

@Composable
internal fun FolioSettingsCard(content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
internal fun FolioChoice(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    content: @Composable () -> Unit) {
    FilterChip(selected, onClick, label = { Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) { content() } },
        modifier = modifier.heightIn(min = 48.dp))
}
@Composable
internal fun FolioPrimaryAction(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), shapes = ButtonDefaults.shapesFor(48.dp), enabled = enabled) { content() }
}
@Composable
internal fun FolioSecondaryAction(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), shapes = ButtonDefaults.shapesFor(48.dp), enabled = enabled) { content() }
}
