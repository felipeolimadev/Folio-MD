package com.felipeserver.nous_readitlater.ui.components

import com.felipeserver.nous_readitlater.*
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.clear
import com.nous.designsystem.ui.theme.Candy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** One action in a shared floating toolbar capsule. */
data class ReaderToolbarAction(
    val onClick: () -> Unit,
    val contentDescription: String? = null,
    val enabled: Boolean = true,
    val content: @Composable (Modifier, Boolean) -> Unit,
)

/** A continuous glass capsule that groups independent actions without selected fills. */
@Composable
fun ReaderToolbarActionGroup(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    actions: List<ReaderToolbarAction>,
    selectedIndex: Int = -1,
    contentDescription: String? = null,
) {
    Row(
        modifier = modifier
            .then(if (contentDescription == null) Modifier else Modifier.semantics { this.contentDescription = contentDescription })
            .glassBar(shape = FolioToolbarShape, surface = clear.glass)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            val active = enabled && action.enabled
            BarGlyphButton(
                onClick = action.onClick,
                label = action.contentDescription.orEmpty(),
                size = 48.dp,
                enabled = active,
                modifier = Modifier
                    .weight(1f)
                    .focusable(enabled = active)
                    .readerFocusOutline(CircleShape)
                    .readerKeyboardActivate(enabled = active, onClick = action.onClick),
            ) { action.content(Modifier, active) }
        }
    }
}

@Composable
internal fun Modifier.readerFocusOutline(shape: Shape): Modifier {
    var focused by remember { mutableStateOf(false) }
    return onFocusChanged { focused = it.isFocused }
        .then(if (focused) Modifier.border(2.dp, FolioPalette.Olive, shape) else Modifier)
}

/** Route keyboard activation through the same action without double-firing the inner pressable. */
internal fun Modifier.readerKeyboardActivate(
    enabled: Boolean,
    onClick: () -> Unit,
): Modifier = onPreviewKeyEvent { event ->
    if (!enabled || (event.key != Key.Enter && event.key != Key.Spacebar)) {
        false
    } else {
        when (event.type) {
            KeyEventType.KeyDown -> true
            KeyEventType.KeyUp -> {
                onClick()
                true
            }
            else -> false
        }
    }
}
