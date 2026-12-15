package com.felipeserver.nous_readitlater

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import com.nous.designsystem.ui.LocalPdfColors
import com.nous.designsystem.ui.pdfColors
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nous.designsystem.ui.NousTheme
import com.nous.designsystem.ui.ThemeChoice
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.*

/** Original Folio semantic roles; shared Artefact optics and motion are unchanged. */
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
    val GlassVeilDense: Color @Composable get() = LocalFolioTokens.current.glassVeilDense
}
/** Product corner scale: optical coherence across component categories.
 * Keep circular shapes for scrolling/resizing surfaces to avoid per-frame path masks.
 */
internal val FolioFilterShape = RoundedRectangle(12.dp)
internal val FolioToolbarShape = RoundedRectangle(16.dp)
internal val FolioCardShape = RoundedRectangle(20.dp)
internal val FolioMenuRadius = 20.dp
internal val FolioSheetRadius = 24.dp
internal val FolioDialogRadius = 24.dp
internal const val FolioRefractionPercent = 100
internal const val FolioReadabilityPercent = 12
internal val FolioGlassStyle = GlassStyle(
    blur = 0.3f + 2.1f * FolioReadabilityPercent / 100f,
    refractionAmount = 1.6f * FolioRefractionPercent / 100f,
    refractionHeight = 1.5f, depthEffect = true, chromaticAberration = true,
    highlight = 0.25f, edgeStrength = 0f,
)

internal fun readFolioContour(context: android.content.Context): GlassContour =
    runCatching {
        GlassContour.valueOf(context.getSharedPreferences("nous_preferences", android.content.Context.MODE_PRIVATE)
            .getString("glass_contour", GlassContour.Directional.name) ?: GlassContour.Directional.name)
    }.getOrDefault(GlassContour.Directional)

internal fun readFolioPerformance(context: android.content.Context): GlassPerformanceProfile =
    runCatching {
        GlassPerformanceProfile.valueOf(context.getSharedPreferences("nous_preferences", android.content.Context.MODE_PRIVATE)
            .getString("glass_performance", GlassPerformanceProfile.Adaptive.name) ?: GlassPerformanceProfile.Adaptive.name)
    }.getOrDefault(GlassPerformanceProfile.Adaptive)

internal val LocalFolioPerformance = staticCompositionLocalOf { GlassPerformanceProfile.Adaptive }

internal val LocalFolioContour = staticCompositionLocalOf { GlassContour.Directional }

internal val LocalReduceMotion = staticCompositionLocalOf { false }
internal val LocalReduceTransparency = staticCompositionLocalOf { false }

/** Translate existing Folio preferences to the real Artefact engine, not to a legacy renderer. */
@Composable
internal fun FolioTheme(darkTheme: Boolean, reduceTransparency: Boolean = false, reduceMotion: Boolean = false,
    glass: GlassStyle = FolioGlassStyle,
    performance: GlassPerformanceProfile = GlassPerformanceProfile.Adaptive,
    performanceWindow: android.view.Window? = null, content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    NousTheme(if (darkTheme) ThemeChoice.Dark else ThemeChoice.Light, systemFontOverride = false) {
        LaunchedEffect(context, glass, reduceTransparency, reduceMotion) {
            GlassSettings.update(context, glass)
            GlassSettings.updateReduceTransparency(context, reduceTransparency)
            MotionSettings.update(context, if (reduceMotion) MotionStyle.Calm.copy(press = 0f, stretch = 0f, bloom = 0f) else MotionStyle.Default)
        }
        val p = if (darkTheme) FolioDarkTokens else FolioLightTokens
        val other = if (darkTheme) FolioLightTokens else FolioDarkTokens
        val onPrimary = if (darkTheme) FolioLightTokens.ink else p.surface
        val original = clear
        val palette = original.copy(
            wall = listOf(p.canvas, p.canvas, p.canvas),
            blooms = original.blooms.map { p.canvas to 0f },
            hero = p.ink, heroGlow = p.glassShadow,
            ink = p.ink, inkSoft = p.secondary, inkFaint = p.tertiary,
            line = p.border, glass = p.glassVeil, rim = p.glassHighlightTop,
            frost = p.glassVeilDense, desk = p.canvas, capsule = p.glassVeil,
            tones = original.tones.mapValues { (_, _) -> CardTone(p.surface, p.muted, p.ink, p.olive) },
        )
        val pdf = pdfColors.copy(
            surface = p.surface, surfaceRaised = p.muted, pressed = p.oliveSoft,
            desk = p.canvas, pageEdge = p.border, text = p.ink, textSecondary = p.secondary,
            textTertiary = p.tertiary, icon = p.ink, divider = p.border, handle = p.tertiary,
            accent = p.olive, onAccent = onPrimary, button = p.olive, red = p.clay,
            scrim = p.glassScrim, toast = p.surface, onToast = p.ink, label = p.ink,
            cornerMark = p.tertiary, toolAccent = p.olive, navigatorText = p.ink,
            replyBorder = p.border, home = p.canvas, pageCard = p.surface,
            menu = p.surface, navBand = p.surface, switchOff = p.muted, switchOn = p.olive,
        )
        val scheme = MaterialTheme.colorScheme.copy(
            primary = p.olive, onPrimary = onPrimary, primaryContainer = p.oliveSoft, onPrimaryContainer = p.ink,
            secondary = p.clay, onSecondary = onPrimary, secondaryContainer = p.muted, onSecondaryContainer = p.ink,
            tertiary = p.offline, onTertiary = onPrimary, tertiaryContainer = p.offlineSoft, onTertiaryContainer = p.ink,
            background = p.canvas, onBackground = p.ink, surface = p.surface, onSurface = p.ink,
            surfaceVariant = p.muted, onSurfaceVariant = p.secondary, outline = p.border, outlineVariant = p.border,
            surfaceTint = p.olive, surfaceContainerLowest = p.canvas, surfaceContainerLow = p.surface,
            surfaceContainer = p.surface, surfaceContainerHigh = p.muted, surfaceContainerHighest = p.muted,
            surfaceBright = p.surface, surfaceDim = p.canvas,
            inverseSurface = other.surface, inverseOnSurface = other.ink, inversePrimary = other.olive,
            error = p.error, onError = onPrimary, errorContainer = p.errorSoft, onErrorContainer = p.error,
        )
        val overlays = OverlayMaterial(
            wash = (if (darkTheme) Color(0xFF30362C) else p.surface).copy(alpha = 0.82f),
            ink = p.ink, accent = p.olive, selected = p.oliveSoft,
            edge = (if (darkTheme) Color(0xFF626D55) else p.border).copy(alpha = 0.22f),
            radius = FolioMenuRadius, blur = 24.dp, highlight = 0.25f,
            sheetRadius = FolioSheetRadius, dialogRadius = FolioDialogRadius, continuousDialog = true,
            destructive = p.clay,
        )
        CompositionLocalProvider(
            LocalOverlayMaterial provides overlays,
            LocalFolioContour provides glass.contour,
            LocalFolioPerformance provides performance,
            LocalFolioTokens provides p, LocalClearColors provides palette, LocalPdfColors provides pdf,
            LocalReduceTransparency provides reduceTransparency, LocalReduceMotion provides reduceMotion,
        ) {
            MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
                GlassPerformanceHost(profile = performance, window = performanceWindow) { content() }
            }
        }
    }
}

/** Folio has separate screen and floating navigation layers; the library captures both. */
@Composable
internal fun FolioScene(modifier: Modifier = Modifier, background: @Composable BoxScope.() -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.glassPerformanceThrottle()) {
        GlassStage(wallpaper = { Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) },
            screens = background, chrome = content)
    }
}

@Composable
internal fun FolioGlassSurface(modifier: Modifier = Modifier, shape: Shape = Capsule, optical: Boolean = true,
    style: GlassStyle? = null, content: @Composable () -> Unit) {
    Box(modifier.then(if (optical && !LocalReduceTransparency.current)
        Modifier.glass(shape, wash = clear.glass, styleOverride = style)
        else Modifier.clip(shape).background(FolioPalette.Surface)), contentAlignment = Alignment.Center) { content() }
}

@Composable
internal fun FolioSettingsCard(content: @Composable () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = FolioCardShape,
        wash = FolioPalette.Surface,
        blur = 0.dp,
        styleOverride = GlassStyle.Lite.copy(tint = 1f, highlight = 0.25f, edgeStrength = 0f, contour = LocalFolioContour.current),
        solidSurface = FolioPalette.Surface,
    ) { Column(Modifier.padding(16.dp)) { content() } }
}

@Composable
internal fun FolioChoice(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val selectedFill = FolioPalette.OliveSoft
    GlassChip(onClick, modifier, height = 48.dp, fill = { if (selected) selectedFill else Color.Transparent }, contentPadding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
internal fun FolioPrimaryAction(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    if (enabled) GlassPill(onClick, modifier, tint = FolioPalette.Olive) { androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onPrimary) { content() } }
    else Box(modifier.glass(Capsule, wash = clear.frost).heightIn(min = 48.dp), contentAlignment = Alignment.Center) { content() }
}


/** Content slot adapter: native glass pill, disabled state remains non-interactive. */
@Composable
internal fun FolioSecondaryAction(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    if (enabled) GlassPill(onClick, modifier) { content() }
    else Box(modifier.heightIn(min = 48.dp).glass(Capsule, wash = clear.frost),
        contentAlignment = Alignment.Center) {
        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides FolioPalette.Tertiary) { content() }
    }
}
