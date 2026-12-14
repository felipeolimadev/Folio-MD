package com.felipeserver.nous_readitlater.ui.components

import com.felipeserver.nous_readitlater.*
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.clear
import com.nous.designsystem.ui.theme.Candy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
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
    val shape = RoundedCornerShape(22.dp)
    FolioGlassSurface(
        modifier = modifier.then(
            if (contentDescription == null) Modifier
            else Modifier.semantics { this.contentDescription = contentDescription },
        ),

        shape = shape,
    ) {
        Surface(
            color = Color.Transparent,
            contentColor = FolioPalette.Ink,
            shape = shape,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.sizeIn(minHeight = 48.dp, minWidth = (48 * actions.size).dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                actions.forEach { action ->
                    renderToolbarAction(
                        action = action,
                        enabled = enabled && action.enabled,
                        onClick = action.onClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun renderToolbarAction(
    action: ReaderToolbarAction,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
            .readerFocusOutline(RoundedCornerShape(22.dp))
            .pressable(onClick, enabled = enabled)
            .semantics { this.contentDescription = action.contentDescription ?: "" },
        contentAlignment = Alignment.Center,
    ) {
        action.content(Modifier.wrapContentHeight().wrapContentWidth(), enabled)
    }
}

@Composable
internal fun Modifier.readerFocusOutline(shape: Shape): Modifier {
    var focused by remember { mutableStateOf(false) }
    return onFocusChanged { focused = it.isFocused }
        .then(if (focused) Modifier.border(2.dp, FolioPalette.Olive, shape) else Modifier)
}
