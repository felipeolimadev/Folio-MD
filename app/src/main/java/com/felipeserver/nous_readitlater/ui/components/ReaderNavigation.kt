package com.felipeserver.nous_readitlater.ui.components

import com.felipeserver.nous_readitlater.*

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.itshedimisawi.vitro.glassEffectContainer

/** Deterministic frame sampling for design previews. Production leaves this null
 * and uses the live Compose animation. */
internal val LocalReaderDockPreviewFrame = compositionLocalOf<Float?> { null }
internal val LocalReaderSearchPreviewFrame = compositionLocalOf<Float?> { null }

/** One destination. IDs must be unique within the bar and stable across recompositions. */
@Immutable
data class ReaderNavigationItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
)

/** Localized labels for the search button, text field, and actions. */
@Immutable
data class ReaderNavigationSearchLabels(
    val search: String,
    val placeholder: String = search,
    val close: String,
    val clear: String,
    val backToTabs: String,
)

/** Floating tabs and a separate search control. The caller owns state and compact mode. */
@Composable
fun ReaderFloatingNavigationBar(
    items: List<ReaderNavigationItem>,
    selectedId: String?,
    compact: Boolean,
    query: String,
    searchExpanded: Boolean,
    searchLabels: ReaderNavigationSearchLabels,
    onSelect: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearchOpen: () -> Unit,
    onSearchClose: () -> Unit,
    onSearchCollapseToTabs: () -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
    onSearchSubmit: (String) -> Unit = {},
    autoFocusSearch: Boolean = true,
    imeAlreadyConsumed: Boolean = false,
    readerMode: Boolean = false,
    readingContent: (@Composable (Modifier, Dp, Float) -> Unit)? = null,
) {
    val fieldFocus = remember { FocusRequester() }
    val buttonFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val inspection = LocalInspectionMode.current
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(searchExpanded, inspection) {
        if (!inspection) {
            if (searchExpanded) wasOpen = true
            else if (wasOpen) keyboard?.hide()
        }
    }

    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current || inspection
    var openingSearch by remember { mutableStateOf(false) }
    val openSearch by rememberUpdatedState(onSearchOpen)
    val requestSearch = {
        if (!readerMode && !openingSearch) {
            if (reduceMotion) openSearch() else openingSearch = true
        }
    }
    val compactAnimation = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (compact && !searchExpanded) 1f else 0f,
        animationSpec = FolioMotion.standard<Float>(reduceMotion, 280),
        label = "FolioDockCompactMorph",
    )
    val compactProgress = compactAnimation.value.coerceIn(0f, 1f)
    val morphState = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (readerMode && readingContent != null) 1f else 0f,
        animationSpec = FolioMotion.standard<Float>(reduceMotion, FolioMotion.SpatialDuration),
        label = "FolioScreenDockMorph",
    )
    val morph = (LocalReaderDockPreviewFrame.current ?: morphState.value).coerceIn(0f, 1f)
    val navigationHeight = (64f - 12f * compactProgress).dp
    val height = (navigationHeight.value * (1f - morph) + 48f * morph).dp


    val ime = if (imeAlreadyConsumed) 0.dp else with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val expansion by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (searchExpanded || openingSearch) 1f else 0f,
        animationSpec = FolioMotion.reveal<Float>(reduceMotion, searchExpanded || openingSearch),
        label = "FolioSearchMorph",
        finishedListener = { value ->
            if (openingSearch && value >= 1f) {
                openSearch()
                openingSearch = false
            }
        },
    )
    val fraction = (LocalReaderSearchPreviewFrame.current ?: expansion).coerceIn(0f, 1f)
    val selected = items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val accent = FolioPalette.Olive
    val searchIcon = androidx.compose.material.icons.Icons.Outlined.Search
    val closeIcon = androidx.compose.material.icons.Icons.Outlined.Close
    val backIcon = androidx.compose.material.icons.Icons.AutoMirrored.Outlined.ArrowBack
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
            .height(height + 56.dp)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to MaterialTheme.colorScheme.background.copy(alpha = 0f),
                        .38f to MaterialTheme.colorScheme.background.copy(alpha = .92f),
                        1f to MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .padding(
                start = (16f + 4f * morph).dp,
                end = (16f + 4f * morph).dp,
                bottom = maxOf(12.dp, bottomInset, ime),
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val gap = (12f * (1f - morph)).dp
        val available = (maxWidth - gap).coerceAtLeast(0.dp)
        val right = ((navigationHeight + (available - navigationHeight * 2) * fraction) * (1f - morph)).coerceIn(0.dp, available)
        val left = (available - right).coerceAtLeast(0.dp)
        Row(
            modifier = Modifier.glassEffectContainer(spacing = 0.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(left).testTag("folio-dock-main-capsule"), contentAlignment = Alignment.Center) {
                if (readingContent != null && morph >= .5f) {
                    readingContent(Modifier.width(left), height, ((morph - .5f) * 2f).coerceIn(0f, 1f))
                } else if (searchExpanded || openingSearch || fraction > 0.12f) {
                    Box(Modifier.width((available - right).coerceAtLeast(0.dp)).height(height), contentAlignment = Alignment.Center) {
                        FolioIconButton(onClick = onSearchCollapseToTabs, size = minOf(height, (available - right).coerceAtLeast(0.dp)),
                            label = searchLabels.backToTabs, surface = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Icon(backIcon, null, tint = FolioPalette.Ink, modifier = Modifier.size(22.dp))
                        }
                    }
                } else if (items.isNotEmpty()) {
                    FolioNavigationBar(
                        tabs = items.map { item -> FolioNavItem(item.label,
                            if (item.id == selectedId) item.selectedIcon else item.icon, accent, item.label) },
                        selected = selected, onSelect = { index -> if (!readerMode) items.getOrNull(index)?.let { onSelect(it.id) } },
                        modifier = Modifier.width((available - right).coerceAtLeast(0.dp)),
                        height = height, labelReveal = (1f - compactProgress) * (1f - 2f * morph).coerceIn(0f, 1f),
                    )
                } else {
                    Spacer(Modifier.width((available - right).coerceAtLeast(0.dp)))
                }
            }
            if (right >= 1.dp) {
                if (searchExpanded || openingSearch || fraction > 0.01f) {
                    Row(
                        Modifier.width(right).height(height).materialBar(shape = CircleShape, surface = MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (openingSearch || (LocalReaderSearchPreviewFrame.current != null && fraction > 0f)) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = ((height.value - 34f) / 2f).coerceAtLeast(0f).dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(searchIcon, null, tint = FolioPalette.Ink, modifier = Modifier.size(22.dp))
                                if (right >= 100.dp) {
                                    Text(
                                        searchLabels.placeholder,
                                        modifier = Modifier.graphicsLayer { alpha = ((fraction - .2f) / .8f).coerceIn(0f, 1f) },
                                        color = FolioPalette.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else if (searchExpanded && right >= 100.dp) {
                            FolioTextField(
                                value = query, onValueChange = onQueryChange,
                                placeholder = searchLabels.placeholder,
                                modifier = Modifier.weight(1f).semantics { contentDescription = searchLabels.search },
                                focus = fieldFocus, accent = FolioPalette.Olive, errorColor = FolioPalette.Clay,
                                containerColor = Color.Transparent,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); onSearchSubmit(query) }),
                            )
                            if (query.isNotEmpty() && right >= 180.dp) {
                                FolioToolbarIconButton({ onQueryChange("") }, searchLabels.clear, size = 48.dp) {
                                    Icon(closeIcon, null, tint = FolioPalette.Secondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            FolioToolbarIconButton(onSearchClose, searchLabels.close, size = 48.dp) {
                                Icon(closeIcon, null, tint = FolioPalette.Ink, modifier = Modifier.size(22.dp))
                            }
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(searchIcon, null, tint = FolioPalette.Ink, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                    // The field only exists once the new glass capsule is wide enough.
                    LaunchedEffect(searchExpanded, right >= 100.dp, inspection, autoFocusSearch) {
                        if (searchExpanded && right >= 100.dp && !inspection && autoFocusSearch) {
                            withFrameNanos { }
                            fieldFocus.requestFocus()
                            keyboard?.show()
                        }
                    }
                } else {
                    // The detached search capsule contracts into the dock's right edge.
                    val useGlassSearch = LocalFolioGlassBackdrop.current != null && !LocalReduceTransparency.current
                    val searchInteraction = remember { MutableInteractionSource() }
                    Box(Modifier.width(right).height(height), contentAlignment = Alignment.Center) {
                        FolioIconButton(
                            onClick = requestSearch,
                            modifier = Modifier
                                .then(
                                    if (useGlassSearch) Modifier.folioGlassSurface(
                                        shape = CircleShape,
                                        fallbackSurface = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        interactive = true,
                                        interactionSource = searchInteraction,
                                    ) else Modifier,
                                )
                                .focusRequester(buttonFocus)
                                .focusable(enabled = !readerMode)
                                .readerFocusOutline(CircleShape)
                                .readerKeyboardActivate(enabled = !readerMode, onClick = requestSearch),
                            size = minOf(height, right),
                            label = if (readerMode) null else searchLabels.search,
                            surface = if (useGlassSearch) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
                            interactionSource = searchInteraction,
                        ) {
                            if (right >= 22.dp) Icon(searchIcon, null, tint = FolioPalette.Ink, modifier = Modifier.size(22.dp))
                        }
                    }
                    LaunchedEffect(wasOpen, inspection) {
                        if (wasOpen && !inspection) { withFrameNanos { }; buttonFocus.requestFocus() }
                    }
                }
            }
        }
    }
}
