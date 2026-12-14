package com.felipeserver.nous_readitlater

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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

/** Folio's semantic roles resolved exclusively from the experimental library. */
internal object FolioPalette {
    val Canvas: Color @Composable get() = clear.canvas
    val Surface: Color @Composable get() = clear.solidPanel
    val Ink: Color @Composable get() = clear.ink
    val Secondary: Color @Composable get() = clear.inkSoft
    val Tertiary: Color @Composable get() = clear.inkSoft
    val Border: Color @Composable get() = clear.line
    val Olive: Color @Composable get() = Candy.Sky
    val OliveSoft: Color @Composable get() = clear.tone(Tone.Sky).bottom
    val Clay: Color @Composable get() = Candy.Tomato
    val Muted: Color @Composable get() = clear.glass
    val Offline: Color @Composable get() = Candy.Grape
    val OfflineSoft: Color @Composable get() = clear.tone(Tone.Lavender).bottom
    val GlassVeilDense: Color @Composable get() = clear.frost
}
internal val LocalReduceMotion = staticCompositionLocalOf { false }
internal val LocalReduceTransparency = staticCompositionLocalOf { false }

/** Translate existing Folio preferences to the real Artefact engine, not to a legacy renderer. */
@Composable
internal fun FolioTheme(darkTheme: Boolean, reduceTransparency: Boolean = false, reduceMotion: Boolean = false,
    glass: GlassStyle = GlassStyle.Crystal, content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    NousTheme(if (darkTheme) ThemeChoice.Dark else ThemeChoice.Light) {
        LaunchedEffect(context, glass, reduceTransparency, reduceMotion) {
            GlassSettings.update(context, glass)
            GlassSettings.updateReduceTransparency(context, reduceTransparency)
            MotionSettings.update(context, if (reduceMotion) MotionStyle.Calm.copy(press = 0f, stretch = 0f, bloom = 0f) else MotionStyle.Default)
        }
        CompositionLocalProvider(LocalReduceTransparency provides reduceTransparency, LocalReduceMotion provides reduceMotion) { content() }
    }
}

/** Folio has separate screen and floating navigation layers; the library captures both. */
@Composable
internal fun FolioScene(modifier: Modifier = Modifier, background: @Composable BoxScope.() -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(modifier) {
        GlassStage(wallpaper = { Aurora(AuroraMoods.Desk, Modifier.fillMaxSize()) },
            screens = background, chrome = content)
    }
}

@Composable
internal fun FolioGlassSurface(modifier: Modifier = Modifier, shape: Shape = Capsule, optical: Boolean = true,
    style: GlassStyle? = null, content: @Composable () -> Unit) {
    Box(modifier.then(if (optical && !LocalReduceTransparency.current)
        Modifier.glass(shape, wash = clear.glass, styleOverride = style)
        else Modifier.clip(shape).background(clear.solidPanel)), contentAlignment = Alignment.Center) { content() }
}

@Composable
internal fun FolioSettingsCard(content: @Composable () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { content() } }
}

@Composable
internal fun FolioChoice(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    GlassChip(onClick, modifier, height = 48.dp, fill = { if (selected) Candy.Sky.copy(alpha = 0.20f) else Color.Transparent }, contentPadding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
internal fun FolioPrimaryAction(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    if (enabled) GlassPill(onClick, modifier, tint = Candy.Sky) { content() }
    else Box(modifier.glass(Capsule, wash = clear.frost).heightIn(min = 48.dp), contentAlignment = Alignment.Center) { content() }
}
