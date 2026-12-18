package com.felipeserver.nous_readitlater

import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuDropdownProvider
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Search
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlin.math.roundToInt

internal object SaveReaderQuoteMenuKey
internal object HighlightReaderQuoteMenuKey
internal object SpeakReaderQuoteMenuKey

// Session lifetime is owned by Compose selection. Cancellation (drag, scroll,
// disposal) removes the menu; a completed old session cannot clear a new one.
private class FolioMenuSession(val data: TextContextMenuDataProvider, val toolbar: Boolean) : TextContextMenuSession {
    val closed = CompletableDeferred<Unit>()
    override fun close() { closed.complete(Unit) }
}

private class FolioMenuProvider : TextContextMenuProvider {
    private val mutex = MutatorMutex()
    var session by mutableStateOf<FolioMenuSession?>(null)
        private set

    override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) =
        show(dataProvider, toolbar = true)

    suspend fun show(dataProvider: TextContextMenuDataProvider, toolbar: Boolean) {
        mutex.mutate {
            val opened = FolioMenuSession(dataProvider, toolbar)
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
    val dropdown = remember(provider) {
        object : TextContextMenuProvider {
            override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) =
                provider.show(dataProvider, toolbar = false)
        }
    }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    Box(modifier.onGloballyPositioned { coordinates = it }, propagateMinConstraints = true) {
        CompositionLocalProvider(
            LocalTextContextMenuToolbarProvider provides provider,
            LocalTextContextMenuDropdownProvider provides dropdown,
        ) { content() }
        val session = provider.session
        if (session != null) {
            BackHandler { session.close(); onDismiss() }
            val actions = session.data.data().components.filterIsInstance<TextContextMenuItem>()
            val byKey = actions.associateBy { it.key }
            val primary = listOfNotNull(
                byKey[TextContextMenuKeys.CopyKey]?.let { FolioMenuAction("Copiar", "Copiar", Icons.Outlined.ContentCopy) { it.onClick(session) } },
                byKey[HighlightReaderQuoteMenuKey]?.let { FolioMenuAction("Destacar", "Salvar destaque", Icons.Outlined.Highlight) { it.onClick(session) } },
                byKey[SaveReaderQuoteMenuKey]?.let { FolioMenuAction("Nota", "Salvar como nota", Icons.Outlined.EditNote) { it.onClick(session) } },
                byKey[SpeakReaderQuoteMenuKey]?.let { FolioMenuAction("Ouvir", "Ouvir trecho", Icons.Outlined.VolumeUp) { it.onClick(session) } },
                byKey[TextContextMenuKeys.SelectAllKey]?.let { FolioMenuAction("Tudo", "Selecionar tudo", Icons.Outlined.SelectAll) { it.onClick(session) } },
            )
            if (primary.isNotEmpty()) {
                // Same Compose window: do not steal focus or create an Android
                // floating toolbar. Only the action surface receives touches.
                Layout(
                    modifier = Modifier.matchParentSize(),
                    content = {
                        FolioSelectionMenu(primary)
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
                            } else if (session.toolbar) folioToolbarSelectionBounds(bounds) else bounds
                            val offset = folioSelectionMenuPosition(position, size,
                                IntSize(placeable.width, placeable.height), margin, 8.dp.roundToPx(),
                                handleClearance = if (session.toolbar) 25.dp.roundToPx() else 0)
                            if (offset != null) placeable.place(offset.x, offset.y)
                        }
                    }
                }
            }
        }
    }
}

// Foundation 1.12.1 SelectionManager.getContentRect adds HandleHeight.value * 4
// (100 raw pixels) to the bottom for the platform floating toolbar. Restore
// the selected region here and reserve our own density-aware 25 dp for handles.
// Recheck this adapter against the resolved Foundation source on upgrades.
internal fun folioToolbarSelectionBounds(bounds: Rect): Rect =
    bounds.copy(bottom = (bounds.bottom - 100f).coerceAtLeast(bounds.top))

// Prefer above; flip below near the top, then clamp for multi-line selections.
// Offscreen selection must not leave a floating menu over unrelated text.
internal fun folioSelectionMenuPosition(
    bounds: Rect, viewport: IntSize, menu: IntSize, margin: Int, gap: Int,
    handleClearance: Int = 0,
): IntOffset? {
    if (!bounds.left.isFinite() || !bounds.top.isFinite() ||
        !bounds.right.isFinite() || !bounds.bottom.isFinite() ||
        bounds.bottom < 0 || bounds.top > viewport.height ||
        bounds.right < 0 || bounds.left > viewport.width) return null
    val maxX = (viewport.width - menu.width - margin).coerceAtLeast(margin)
    val maxY = (viewport.height - menu.height - margin).coerceAtLeast(margin)
    val above = bounds.top.roundToInt() - gap - menu.height
    val below = bounds.bottom.roundToInt() + gap + handleClearance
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

internal fun folioSelectedTextActions(context: android.content.Context, selectedText: String): List<FolioMenuAction> =
    listOf(
        FolioMenuAction(
            "Definir", "Pesquisar definição do trecho selecionado", Icons.Outlined.Search,
        ) { ReaderTextActions.launchDefinitionSearch(context, selectedText) },
        FolioMenuAction(
            "Traduzir", "Escolher um aplicativo para traduzir somente o trecho selecionado", Icons.Outlined.Language,
        ) { ReaderTextActions.launchTranslation(context, selectedText) },
    )

@Composable
internal fun FolioSelectionMenu(actions: List<FolioMenuAction>) {
    val reduceMotion = LocalReduceMotion.current
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(if (appeared || reduceMotion) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 140), label = "selection menu")
    FolioCard(
        modifier = Modifier.widthIn(max = 340.dp).graphicsLayer {
            alpha = progress
            scaleX = .96f + .04f * progress
            scaleY = scaleX
        }.testTag("folio-selection-menu"),
        shape = MaterialTheme.shapes.large, wash = FolioPalette.ContainerHigh, blur = 24.dp,
        solidSurface = FolioPalette.Surface,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Wrap only on unusually narrow layouts or large font scales.
            val perRow = (maxWidth / 62.dp).toInt().coerceIn(1, actions.size.coerceAtLeast(1))
            Column {
                actions.chunked(perRow).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        row.forEach { action ->
                            Column(
                                Modifier.weight(1f).heightIn(min = 56.dp)
                                    .semantics { contentDescription = action.accessibilityLabel }
                                    .folioClick(onClick = action.onClick),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(action.icon, null, tint = FolioPalette.Ink, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.height(3.dp))
                                Text(action.label, style = MaterialTheme.typography.labelMedium,
                                    color = FolioPalette.Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                }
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
            FolioMenuAction("Copiar", "Copiar", Icons.Outlined.ContentCopy) {},
            FolioMenuAction("Destacar", "Salvar destaque", Icons.Outlined.Highlight) {},
            FolioMenuAction("Nota", "Salvar como nota", Icons.Outlined.EditNote) {},
            FolioMenuAction("Ouvir", "Ouvir trecho", Icons.Outlined.VolumeUp) {},
            FolioMenuAction("Tudo", "Selecionar tudo", Icons.Outlined.SelectAll) {},
        ))
    }
}

/** The reader dock is the only presentation of the selection actions in production.
 * Keep Compose's selection/handles/keyboard gestures, but never open an OS toolbar.
 */
@Composable
internal fun FolioDockSelectionHost(selection: SelectionState, content: @Composable () -> Unit) {
    val silentProvider = remember {
        object : TextContextMenuProvider {
            override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
                awaitCancellation()
            }
        }
    }
    BackHandler(enabled = selection.selectedTexts.any { it.text.isNotBlank() }) { selection.clear() }
    CompositionLocalProvider(
        LocalTextContextMenuToolbarProvider provides silentProvider,
        LocalTextContextMenuDropdownProvider provides silentProvider,
        content = content,
    )
}

@Suppress("DEPRECATION")
@Composable
internal fun rememberFolioDockSelectionActions(
    selection: SelectionState,
    onNote: (String) -> Unit,
    onHighlight: (String, Int?) -> Unit,
    highlightMatches: (String, Int?) -> List<String> = { _, _ -> emptyList() },
    onRemoveHighlight: (List<String>) -> Unit = {},
): List<FolioMenuAction> {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val active by remember(selection) { derivedStateOf { selection.selectedTexts.any { it.text.isNotBlank() } } }
    if (!active) return emptyList()
    fun selectedQuote(): Pair<String, Int?> {
        val parts = selection.selectedTexts
        val quote = parts.joinToString("\n") { it.text }.trim()
        val block = parts.firstNotNullOfOrNull {
            it.getStringAnnotations(FOLIO_BLOCK_TAG, 0, it.length).firstOrNull()?.item?.toIntOrNull()
        }
        return quote to block
    }
    val (quote, block) = selectedQuote()
    val removing = highlightMatches(quote, block).isNotEmpty()
    fun withQuote(action: (String, Int?) -> Unit) {
        val (text, item) = selectedQuote()
        if (text.isNotBlank()) {
            selection.clear()
            action(text, item)
        }
    }
    return listOf(
        FolioMenuAction("Copiar", "Copiar", Icons.Outlined.ContentCopy) {
            val text = androidx.compose.ui.text.buildAnnotatedString {
                selection.selectedTexts.forEachIndexed { index, part ->
                    if (index > 0) append("\n")
                    append(part.text)
                }
            }
            if (text.isNotEmpty()) clipboard.setText(text)
            selection.clear()
        },
        if (removing) FolioMenuAction("Remover", "Remover destaque", Icons.Outlined.Close) {
            withQuote { text, item ->
                val ids = highlightMatches(text, item)
                if (ids.isNotEmpty()) onRemoveHighlight(ids)
            }
        } else FolioMenuAction("Destacar", "Salvar destaque", Icons.Outlined.Highlight) {
            withQuote { text, item ->
                // A Room observation can arrive between composition and tap.
                val ids = highlightMatches(text, item)
                if (ids.isEmpty()) onHighlight(text, item)
            }
        },
        FolioMenuAction("Nota", "Salvar como nota", Icons.Outlined.EditNote) { withQuote { quote, _ -> onNote(quote) } },
        *folioSelectedTextActions(context, quote).toTypedArray(),
        FolioMenuAction("Fechar", "Cancelar seleção", Icons.Outlined.Close) { selection.clear() },
    )
}

@Composable
internal fun FolioSelectionDockContent(actions: List<FolioMenuAction>, enabled: Boolean = true) {
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("folio-selection-dock")) {
        val perRow = ((maxWidth - 8.dp) / (54.dp * fontScale.coerceAtLeast(1f))).toInt()
            .coerceIn(1, actions.size.coerceAtLeast(1))
        Column {
            actions.chunked(perRow).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    row.forEach { action ->
                        Column(
                            Modifier.weight(1f).heightIn(min = 56.dp)
                                .semantics { contentDescription = action.accessibilityLabel }
                                .folioClick(onClick = action.onClick, enabled = enabled).padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(action.icon, null, tint = FolioPalette.Ink, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.height(3.dp))
                            Text(action.label, style = MaterialTheme.typography.labelSmall,
                                color = FolioPalette.Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Ações de texto · claro", showBackground = true, widthDp = 393)
@Composable
private fun FolioSelectedTextActionsLightPreview() {
    FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
        androidx.compose.material3.Surface(color = FolioPalette.Canvas) {
            FolioSelectionDockContent(folioSelectedTextActions(LocalContext.current, "Extensions of the mind"))
        }
    }
}

@Preview(name = "Ações de texto · escuro", showBackground = true, widthDp = 393, uiMode = 32)
@Composable
private fun FolioSelectedTextActionsDarkPreview() {
    FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
        androidx.compose.material3.Surface(color = FolioPalette.Canvas) {
            FolioSelectionDockContent(folioSelectedTextActions(LocalContext.current, "Extensions of the mind"))
        }
    }
}
