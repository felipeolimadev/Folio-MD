package com.felipeserver.nous_readitlater

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuDropdownProvider
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.nous.designsystem.ui.LucideIcons
import com.nous.designsystem.ui.glass.GlassCard
import com.nous.designsystem.ui.glass.pressable
import kotlinx.coroutines.CompletableDeferred
import kotlin.math.roundToInt

internal object SaveReaderQuoteMenuKey
internal object HighlightReaderQuoteMenuKey
internal object SpeakReaderQuoteMenuKey

// Session lifetime is owned by Compose selection. Cancellation (drag, scroll,
// disposal) removes the menu; a completed old session cannot clear a new one.
private class FolioMenuSession(val data: TextContextMenuDataProvider) : TextContextMenuSession {
    val closed = CompletableDeferred<Unit>()
    override fun close() { closed.complete(Unit) }
}

private class FolioMenuProvider : TextContextMenuProvider {
    private val mutex = MutatorMutex()
    var session by mutableStateOf<FolioMenuSession?>(null)
        private set

    override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
        mutex.mutate {
            val opened = FolioMenuSession(dataProvider)
            session = opened
            try { opened.closed.await() }
            finally { if (session === opened) session = null }
        }
    }
}

@Composable
internal fun FolioTextContextMenuHost(
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val provider = remember { FolioMenuProvider() }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    Box(modifier.onGloballyPositioned { coordinates = it }, propagateMinConstraints = true) {
        CompositionLocalProvider(
            LocalTextContextMenuToolbarProvider provides provider,
            LocalTextContextMenuDropdownProvider provides provider,
        ) { content() }
        val session = provider.session
        if (session != null) {
            BackHandler { session.close(); onDismiss() }
            val actions = session.data.data().components.filterIsInstance<TextContextMenuItem>()
            val byKey = actions.associateBy { it.key }
            val primary = listOfNotNull(
                byKey[TextContextMenuKeys.CopyKey]?.let { FolioMenuAction("Copiar", "Copiar", LucideIcons.Copy) { it.onClick(session) } },
                byKey[HighlightReaderQuoteMenuKey]?.let { FolioMenuAction("Destacar", "Salvar destaque", LucideIcons.Highlighter) { it.onClick(session) } },
                byKey[SaveReaderQuoteMenuKey]?.let { FolioMenuAction("Nota", "Salvar como nota", LucideIcons.FilePenLine) { it.onClick(session) } },
                byKey[SpeakReaderQuoteMenuKey]?.let { FolioMenuAction("Ouvir", "Ouvir trecho", LucideIcons.Volume2) { it.onClick(session) } },
            )
            val selectAll = byKey[TextContextMenuKeys.SelectAllKey]
            if (primary.isNotEmpty() || selectAll != null) {
                // Same Compose window: do not steal focus or create an Android
                // floating toolbar. Only the action surface receives touches.
                Layout(
                    modifier = Modifier.matchParentSize(),
                    content = {
                        FolioSelectionMenu(primary, selectAll?.let { { it.onClick(session) } })
                    },
                ) { measurables, constraints ->
                    val size = IntSize(constraints.maxWidth, constraints.maxHeight)
                    val margin = 12.dp.roundToPx()
                    val placeable = measurables.single().measure(constraints.copy(
                        minWidth = 0, minHeight = 0,
                        maxWidth = (size.width - margin * 2).coerceAtLeast(0),
                    ))
                    layout(size.width, size.height) {
                        val anchor = coordinates?.takeIf { it.isAttached }
                        if (anchor != null) {
                            val bounds = session.data.contentBounds(anchor)
                            val position = if (bounds == Rect.Zero) {
                                val point = session.data.position(anchor)
                                Rect(point.x, point.y, point.x, point.y)
                            } else bounds
                            val offset = folioSelectionMenuPosition(position, size,
                                IntSize(placeable.width, placeable.height), margin, 14.dp.roundToPx())
                            if (offset != null) placeable.place(offset.x, offset.y)
                        }
                    }
                }
            }
        }
    }
}

// Prefer above; flip below near the top, then clamp for multi-line selections.
// Offscreen selection must not leave a floating menu over unrelated text.
internal fun folioSelectionMenuPosition(
    bounds: Rect, viewport: IntSize, menu: IntSize, margin: Int, gap: Int,
): IntOffset? {
    if (!bounds.left.isFinite() || !bounds.top.isFinite() ||
        !bounds.right.isFinite() || !bounds.bottom.isFinite() ||
        bounds.bottom < 0 || bounds.top > viewport.height ||
        bounds.right < 0 || bounds.left > viewport.width) return null
    val maxX = (viewport.width - menu.width - margin).coerceAtLeast(margin)
    val maxY = (viewport.height - menu.height - margin).coerceAtLeast(margin)
    val above = bounds.top.roundToInt() - gap - menu.height
    val below = bounds.bottom.roundToInt() + gap
    val y = when {
        above >= margin -> above
        below <= maxY -> below
        else -> if (bounds.top > viewport.height - bounds.bottom) above else below
    }
    return IntOffset(
        (bounds.center.x.roundToInt() - menu.width / 2).coerceIn(margin, maxX),
        y.coerceIn(margin, maxY),
    )
}

internal data class FolioMenuAction(
    val label: String, val accessibilityLabel: String, val icon: ImageVector, val onClick: () -> Unit,
)

@Composable
internal fun FolioSelectionMenu(actions: List<FolioMenuAction>, onSelectAll: (() -> Unit)? = null) {
    val reduceMotion = LocalReduceMotion.current
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(if (appeared || reduceMotion) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 140), label = "selection menu")
    GlassCard(
        modifier = Modifier.widthIn(max = 340.dp).graphicsLayer {
            alpha = progress
            scaleX = .96f + .04f * progress
            scaleY = scaleX
        }.testTag("folio-selection-menu"),
        shape = FolioCardShape, wash = FolioPalette.GlassVeilDense, blur = 24.dp,
        solidSurface = FolioPalette.Surface,
    ) {
        if (actions.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                actions.forEach { action ->
                    Column(
                        Modifier.weight(1f).heightIn(min = 56.dp)
                            .semantics { contentDescription = action.accessibilityLabel }
                            .pressable(onClick = action.onClick),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(action.icon, null, tint = FolioPalette.Ink, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(3.dp))
                        Text(action.label, style = MaterialTheme.typography.labelMedium,
                            color = FolioPalette.Ink)
                    }
                }
            }
        }
        if (onSelectAll != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
                .heightIn(min = 48.dp).pressable(onClick = onSelectAll), contentAlignment = Alignment.Center) {
                Text("Selecionar tudo", style = MaterialTheme.typography.labelMedium, color = FolioPalette.Ink)
            }
        }
    }
}

@Preview(name = "Menu de seleção claro", showBackground = true, widthDp = 393)
@Preview(name = "Menu de seleção escuro", showBackground = true, widthDp = 393, uiMode = 32)
@Composable
private fun FolioSelectionMenuPreview() {
    FolioTheme(darkTheme = androidx.compose.foundation.isSystemInDarkTheme(), reduceTransparency = true, reduceMotion = true) {
        FolioSelectionMenu(listOf(
            FolioMenuAction("Copiar", "Copiar", LucideIcons.Copy) {},
            FolioMenuAction("Destacar", "Salvar destaque", LucideIcons.Highlighter) {},
            FolioMenuAction("Nota", "Salvar como nota", LucideIcons.FilePenLine) {},
            FolioMenuAction("Ouvir", "Ouvir trecho", LucideIcons.Volume2) {},
        ))
    }
}
