package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import io.github.itshedimisawi.vitro.Glass

@Composable
internal fun ReaderMaterialAction(
    label: String,
    active: Boolean = false,
    useRealGlass: Boolean = false,
    refractionPercent: Int = 25,
    readabilityPercent: Int = 80,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val useGlass = useRealGlass && LocalFolioGlassBackdrop.current != null && !LocalReduceTransparency.current
    if (useGlass) {
        val interaction = remember { MutableInteractionSource() }
        val scheme = MaterialTheme.colorScheme
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = label }
                .folioGlassSurface(
                    shape = CircleShape,
                    glass = Glass.Regular.tint(scheme.primaryContainer.copy(alpha = if (active) .55f else .22f)),
                    interactive = true,
                    interactionSource = interaction,
                ),
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = Color.Transparent,
                contentColor = if (active) scheme.onPrimary else scheme.onSecondaryContainer,
            ),
            interactionSource = interaction,
        ) { content() }
        return
    }
    FolioIconButton(
        onClick = onClick,
        size = 48.dp,
        tint = if (active) FolioPalette.Olive else Color.Unspecified,
        label = label,
        surface = if (useRealGlass) Color.Unspecified else FolioPalette.Surface,
    ) { content() }
}
