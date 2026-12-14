package com.felipeserver.nous_readitlater.ui.components

import com.felipeserver.nous_readitlater.*
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.clear
import com.nous.designsystem.ui.theme.Candy

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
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

/** Application preference in addition to the platform animation duration scale. */
val LocalReaderReduceMotion = compositionLocalOf { false }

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
) {
    val fieldFocus = remember { FocusRequester() }
    val buttonFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val inspection = LocalInspectionMode.current
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(searchExpanded, inspection) {
        if (inspection) return@LaunchedEffect
        if (searchExpanded) {
            wasOpen = true
            withFrameNanos { }
            fieldFocus.requestFocus()
            keyboard?.show()
        } else if (wasOpen) {
            wasOpen = false
            keyboard?.hide()
            withFrameNanos { }
            buttonFocus.requestFocus()
        }
    }

    val motion = if (LocalReaderReduceMotion.current || inspection) snap<Dp>() else
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val density = LocalDensity.current
    val reservedLabelHeight = with(density) { 18.sp.toDp() }
    val targetHeight = when {
        searchExpanded -> maxOf(56.dp, reservedLabelHeight + 24.dp)
        compact -> 52.dp
        else -> maxOf(64.dp, reservedLabelHeight + 44.dp)
    }
    val gap by animateDpAsState(if (compact && !searchExpanded) 10.dp else 12.dp, motion)
    val height by animateDpAsState(targetHeight, motion)
    val ime = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().padding(
            start = 16.dp, end = 16.dp, bottom = maxOf(12.dp, bottomInset, ime),
        ),
        contentAlignment = Alignment.Center,
    ) {
        val available = (maxWidth - gap).coerceAtLeast(0.dp)
        val rightWidth by animateDpAsState(
            when {
                searchExpanded -> available - 52.dp
                compact -> 52.dp
                else -> 64.dp
            }.coerceIn(0.dp, available), motion,
        )
        val right = rightWidth.coerceIn(0.dp, available)
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            NavigationSurface(Modifier.width(available - right).height(height)) {
                if (searchExpanded) {
                    NavigationButton(searchLabels.backToTabs, DockGlyph.Back, onSearchCollapseToTabs, Modifier.fillMaxSize())
                } else NavigationTabs(items, selectedId, compact, onSelect)
            }
            var fieldFocused by remember { mutableStateOf(false) }
            NavigationSurface(Modifier.width(right).height(height), focused = searchExpanded && fieldFocused) {
                if (searchExpanded) {
                    Row(Modifier.fillMaxSize().padding(start = 8.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).focusRequester(fieldFocus)
                                .onFocusChanged { fieldFocused = it.isFocused }
                                .semantics { contentDescription = searchLabels.search },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = FolioPalette.Ink),
                            cursorBrush = SolidColor(FolioPalette.Olive),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                keyboard?.hide()
                                onSearchSubmit(query)
                            }),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (query.isEmpty()) Text(
                                        searchLabels.placeholder, color = FolioPalette.Ink,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    inner()
                                }
                            },
                        )
                        if (query.isNotEmpty() && right >= 180.dp) {
                            NavigationButton(searchLabels.clear, DockGlyph.Clear, onClick = { onQueryChange("") })
                        }
                        NavigationButton(searchLabels.close, DockGlyph.Close, onSearchClose)
                    }
                } else NavigationButton(
                    searchLabels.search, DockGlyph.Search, onSearchOpen,
                    Modifier.fillMaxSize().focusRequester(buttonFocus),
                )
            }
        }
    }
}

@Composable
private fun NavigationSurface(modifier: Modifier, focused: Boolean = false, content: @Composable () -> Unit) {
    FolioGlassSurface(modifier, Capsule) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = if (focused) BorderStroke(2.dp, FolioPalette.Olive) else null,
            shadowElevation = 0.dp,
        ) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() } }
    }
}

@Composable
private fun NavigationTabs(items: List<ReaderNavigationItem>, selectedId: String?, compact: Boolean, onSelect: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val scroll = maxWidth < (48 * items.size).dp
        Row(
            modifier = Modifier.fillMaxSize().selectableGroup()
                .then(if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item -> key(item.id) {
                val selected = item.id == selectedId
                val color = if (selected) FolioPalette.Olive else FolioPalette.Secondary
                Column(
                    modifier = (if (scroll) Modifier.width(56.dp) else Modifier.weight(1f))
                        .fillMaxHeight().clip(CircleShape).readerFocusOutline(CircleShape)
                        .selectable(selected, role = Role.Tab, onClick = { onSelect(item.id) })
                        .then(if (compact) Modifier.semantics { contentDescription = item.label } else Modifier),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(if (selected) item.selectedIcon else item.icon, null, Modifier.size(22.dp), color)
                    if (!compact) Text(
                        item.label, Modifier.padding(horizontal = 4.dp), color = FolioPalette.Ink,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else null,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            } }
        }
    }
}

private enum class DockGlyph { Search, Back, Clear, Close }

@Composable
private fun NavigationButton(label: String, glyph: DockGlyph, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick, modifier = modifier.size(48.dp).readerFocusOutline(CircleShape).semantics { contentDescription = label }) {
        val color = FolioPalette.Ink
        val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        Canvas(Modifier.size(22.dp)) {
            val w = size.width; val h = size.height; val stroke = 2.dp.toPx()
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, Offset(w*x1,h*y1), Offset(w*x2,h*y2), stroke, StrokeCap.Round)
            when (glyph) {
                DockGlyph.Search -> { drawCircle(color, w*.27f, Offset(w*.42f,h*.42f), style = Stroke(stroke)); line(.63f,.63f,.86f,.86f) }
                DockGlyph.Back -> { val tip = if (rtl) .80f else .20f; line(.20f,.50f,.80f,.50f); line(.50f,.22f,tip,.50f); line(.50f,.78f,tip,.50f) }
                DockGlyph.Close -> { line(.27f,.27f,.73f,.73f); line(.27f,.73f,.73f,.27f) }
                DockGlyph.Clear -> { drawCircle(color,w*.40f,style=Stroke(stroke)); line(.33f,.33f,.67f,.67f); line(.33f,.67f,.67f,.33f) }
            }
        }
    }
}
