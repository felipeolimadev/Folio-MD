package com.felipeserver.nous_readitlater

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Reader-only semantic color that remains independent from the application theme. */
@Immutable
internal data class ReaderColorTokens(
    val highlightBackground: Color,
)

internal val LocalReaderColorTokens = staticCompositionLocalOf {
    ReaderColorTokens(highlightBackground = Color(0xFFFFE2A0))
}
