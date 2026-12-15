package com.felipeserver.nous_readitlater

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Product palette from the original Folio dependency: NOUS 0.1.0-dev.48.1.
// Source: Design-System-NOUS@7e2c3b9ceb3eb380429f77a7656196e9f639495f, NousGeneratedTokens.kt / NousColors.kt.
// Keep these original semantic values; the Artefact engine remains the shared implementation.
@Immutable
internal data class FolioColorTokens(
    val canvas: Color,
    val surface: Color,
    val muted: Color,
    val ink: Color,
    val secondary: Color,
    val tertiary: Color,
    val olive: Color,
    val oliveSoft: Color,
    val clay: Color,
    val border: Color,
    val offline: Color,
    val offlineSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val error: Color,
    val errorSoft: Color,
    val info: Color,
    val infoSoft: Color,
    val glassVeil: Color,
    val glassVeilDense: Color,
    val glassHighlightTop: Color,
    val glassHighlightBottom: Color,
    val glassInnerTop: Color,
    val glassShadow: Color,
    val glassScrim: Color,
    val glassAccent: Color,
)

internal val FolioLightTokens = FolioColorTokens(
    canvas = Color(0xFFF4F1E9),
    surface = Color(0xFFFBF9F4),
    muted = Color(0xFFECE9E0),
    ink = Color(0xFF252922),
    secondary = Color(0xFF64675F),
    tertiary = Color(0xFF5C5E56),
    olive = Color(0xFF58664C),
    oliveSoft = Color(0xFFE4E8DB),
    clay = Color(0xFF944E37),
    border = Color(0xFFDFDDD4),
    offline = Color(0xFF536B53),
    offlineSoft = Color(0xFFE5EBE1),
    warning = Color(0xFF704900),
    warningSoft = Color(0xFFFFE9BC),
    error = Color(0xFF922D24),
    errorSoft = Color(0xFFFFE2DD),
    info = Color(0xFF28587C),
    infoSoft = Color(0xFFE1EFFB),
    glassVeil = Color(0xFFFBF9F4).copy(alpha = .68f),
    glassVeilDense = Color(0xFFFBF9F4).copy(alpha = .88f),
    glassHighlightTop = Color.White.copy(alpha = .88f),
    glassHighlightBottom = Color(0xFFDFDDD4).copy(alpha = .78f),
    glassInnerTop = Color.White.copy(alpha = .45f),
    glassShadow = Color.Black.copy(alpha = .08f),
    glassScrim = Color.Black.copy(alpha = .20f),
    glassAccent = Color(0xFFE4E8DB).copy(alpha = .30f),
)

internal val FolioDarkTokens = FolioColorTokens(
    canvas = Color(0xFF20231E),
    surface = Color(0xFF292D26),
    muted = Color(0xFF32372F),
    ink = Color(0xFFF0EBDD),
    secondary = Color(0xFFC1C2B7),
    tertiary = Color(0xFFA4A69B),
    olive = Color(0xFFB8C99F),
    oliveSoft = Color(0xFF3B4634),
    clay = Color(0xFFE2A087),
    border = Color(0xFF484D43),
    offline = Color(0xFFB5CBAF),
    offlineSoft = Color(0xFF354238),
    warning = Color(0xFFFFD58A),
    warningSoft = Color(0xFF49371A),
    error = Color(0xFFFFB4A9),
    errorSoft = Color(0xFF5A211C),
    info = Color(0xFFB8D5F0),
    infoSoft = Color(0xFF263D53),
    glassVeil = Color(0xFF32372F).copy(alpha = .58f),
    glassVeilDense = Color(0xFF32372F).copy(alpha = .80f),
    glassHighlightTop = Color.White.copy(alpha = .22f),
    glassHighlightBottom = Color(0xFF484D43).copy(alpha = .78f),
    glassInnerTop = Color.White.copy(alpha = .10f),
    glassShadow = Color.Black.copy(alpha = .30f),
    glassScrim = Color.Black.copy(alpha = .40f),
    glassAccent = Color(0xFF3B4634).copy(alpha = .40f),
)

internal val LocalFolioTokens = staticCompositionLocalOf { FolioLightTokens }
