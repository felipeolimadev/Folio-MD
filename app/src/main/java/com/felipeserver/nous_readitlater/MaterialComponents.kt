@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.felipeserver.nous_readitlater

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

// Product-specific call-site composition over stock Material components. No glass rendering.
private fun Modifier.label(value: String?) = if (value.isNullOrEmpty()) this else semantics { contentDescription = value }

internal fun Modifier.folioClick(onClick: () -> Unit, onLongClick: (() -> Unit)? = null,
    role: Role = Role.Button, enabled: Boolean = true): Modifier =
    combinedClickable(enabled = enabled, role = role, onClick = onClick, onLongClick = onLongClick)

@Composable
internal fun FolioCard(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.large,
    wash: Color = MaterialTheme.colorScheme.surfaceContainer, solidSurface: Color? = null,
    content: @Composable ColumnScope.() -> Unit) {
    Card(modifier, shape = shape, colors = CardDefaults.cardColors(containerColor = (solidSurface ?: wash).copy(alpha = 1f)), content = content)
}

@Composable
internal fun FolioFilledButton(onClick: () -> Unit, modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified, surface: Color = Color.Unspecified, height: Dp = 48.dp,
    horizontalPadding: Dp = 16.dp, label: String? = null, shape: Shape = MaterialTheme.shapes.large,
    content: @Composable RowScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colored = tint != Color.Unspecified
    val container = if (colored) tint else if (surface != Color.Unspecified) surface else scheme.secondaryContainer
    val ink = if (colored) scheme.onPrimary else scheme.onSecondaryContainer
    Button(onClick = onClick, modifier = modifier.heightIn(min = height).label(label), shapes = ButtonDefaults.shapes(shape = shape),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = ink),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp), content = content)
}

@Composable
internal fun FolioFilterChip(onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 40.dp,
    fill: (() -> Color)? = null, contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp),
    label: String? = null, content: @Composable RowScope.() -> Unit) {
    val selected = fill?.invoke()?.let { it != Color.Transparent } ?: false
    FilterChip(selected = selected, onClick = onClick, modifier = modifier.heightIn(min = height).label(label),
        label = { Row(content = content) })
}

@Composable
internal fun FolioIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 48.dp,
    tint: Color = Color.Unspecified, surface: Color = Color.Unspecified, label: String? = null,
    ink: Color = Color.Unspecified, interactionSource: MutableInteractionSource? = null, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val active = tint != Color.Unspecified
    FilledTonalIconButton(onClick = onClick, modifier = modifier.size(size).label(label), shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (active) tint else if (surface == Color.Transparent) Color.Transparent
            else if (surface != Color.Unspecified) surface.copy(alpha = 1f) else scheme.secondaryContainer,
            contentColor = if (ink != Color.Unspecified) ink else if (active) scheme.onPrimary else scheme.onSecondaryContainer),
        interactionSource = interactionSource,
        content = content)
}

@Composable
internal fun FolioToolbarIconButton(onClick: () -> Unit, label: String, modifier: Modifier = Modifier,
    size: Dp = 48.dp, enabled: Boolean = true, content: @Composable () -> Unit) {
    IconButton(onClick, modifier.size(size).label(label), enabled = enabled, content = content)
}

@Composable
internal fun FolioBackButton(onBack: () -> Unit, modifier: Modifier = Modifier, label: String? = null) {
    IconButton(onBack, modifier.label(label)) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) }
}

@Composable
internal fun Modifier.materialBar(shape: Shape = MaterialTheme.shapes.extraLarge,
    surface: Color = MaterialTheme.colorScheme.surfaceContainerHigh): Modifier =
    if (shape is CornerBasedShape) {
        folioGlassSurface(shape = shape, fallbackSurface = surface)
    } else {
        clip(shape).background(surface.copy(alpha = 1f))
    }

@Composable
internal fun FolioTextButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, primary: Boolean = false, accent: Color = MaterialTheme.colorScheme.primary) {
    if (primary) Button(onClick, modifier, enabled = enabled) { Text(label) }
    else TextButton(onClick, modifier, enabled = enabled, colors = ButtonDefaults.textButtonColors(contentColor = accent)) { Text(label) }
}

@Composable
internal fun FolioTextField(value: String, onValueChange: (String) -> Unit, placeholder: String,
    modifier: Modifier = Modifier, password: Boolean = false, error: Boolean = false,
    focus: FocusRequester? = null, keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default, singleLine: Boolean = true, enabled: Boolean = true,
    accent: Color = MaterialTheme.colorScheme.primary, errorColor: Color = MaterialTheme.colorScheme.error,
    containerColor: Color = Color.Unspecified) {
    TextField(value, onValueChange, modifier.then(if (focus != null) Modifier.focusRequester(focus) else Modifier),
        placeholder = { Text(placeholder) }, singleLine = singleLine, enabled = enabled, isError = error,
        shape = MaterialTheme.shapes.large, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = if (containerColor == Color.Unspecified) MaterialTheme.colorScheme.surfaceContainerHighest else containerColor,
            unfocusedContainerColor = if (containerColor == Color.Unspecified) MaterialTheme.colorScheme.surfaceContainerHigh else containerColor))
}

@Composable
internal fun FolioSwitch(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, accent: Color = MaterialTheme.colorScheme.primary) {
    Switch(checked, onChange, modifier, colors = SwitchDefaults.colors(checkedTrackColor = accent))
}
@Composable
internal fun FolioSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f, accent: Color = MaterialTheme.colorScheme.primary) {
    Slider(value, onChange, modifier, valueRange = range, colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent))
}
@Composable
internal fun FolioLoadingIndicator(modifier: Modifier = Modifier, size: Dp = 48.dp, color: Color = MaterialTheme.colorScheme.primary, label: String? = null) {
    LoadingIndicator(modifier = modifier.size(size).label(label), color = color)
}

@Composable
internal fun FolioListItem(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary, value: String? = null, destructive: Boolean = false,
    trailing: (@Composable () -> Unit)? = null) {
    ListItem(headlineContent = { Text(label, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) },
        modifier = modifier.folioClick(onClick), leadingContent = icon?.let { { Icon(it, null, tint = accent) } },
        trailingContent = trailing ?: value?.let { { Text(it, style = MaterialTheme.typography.labelMedium) } },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
}

@Composable
internal fun FolioAlertDialog(onDismiss: () -> Unit, title: String?, confirm: String? = null, onConfirm: () -> Unit = {},
    dismiss: String? = null, onDismissButton: (() -> Unit)? = null, confirmEnabled: Boolean = true,
    destructive: Boolean = false, icon: ImageVector? = null, accent: Color = MaterialTheme.colorScheme.primary,
    dismissible: Boolean = true, centered: Boolean = false, destructiveAccent: Color = MaterialTheme.colorScheme.error,
    confirmInk: Color = MaterialTheme.colorScheme.onPrimary, content: @Composable ColumnScope.() -> Unit = {}) {
    AlertDialog(onDismissRequest = { if (dismissible) onDismiss() },
        title = title?.let { { Text(it) } }, icon = icon?.let { { Icon(it, null) } },
        text = { Column(content = content) },
        confirmButton = {
            TextButton(if (confirm == null) onDismiss else onConfirm, enabled = confirmEnabled,
                colors = ButtonDefaults.textButtonColors(contentColor = if (destructive) destructiveAccent else accent)) { Text(confirm ?: "OK") }
        },
        dismissButton = dismiss?.let { { TextButton(onDismissButton ?: onDismiss) { Text(it) } } },
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible))
}

@Composable
internal fun FolioBottomSheet(onDismiss: () -> Unit, title: String? = null, subtitle: String? = null,
    maxHeightFraction: Float = .86f, dismissible: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { dismissible || it != SheetValue.Hidden })
    ModalBottomSheet(onDismissRequest = { if (dismissible) onDismiss() }, sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth()
                    .heightIn(max = maxHeight * maxHeightFraction)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp)
                    .testTag("folio-bottom-sheet-content"),
            ) {
                title?.let { Text(it, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 8.dp)) }
                subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                content()
            }
        }
    }
}

internal data class FolioMenuItem(val label: String, val icon: ImageVector? = null, val destructive: Boolean = false,
    val section: String? = null, val selected: Boolean = false, val onClick: () -> Unit)
@Composable
internal fun FolioDropdownMenu(anchor: Rect, onDismiss: () -> Unit, items: List<FolioMenuItem>) {
    DropdownMenu(expanded = true, onDismissRequest = onDismiss) {
        var section: String? = null
        items.forEach { entry ->
            if (entry.section != null && entry.section != section) {
                Text(entry.section, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelSmall)
                section = entry.section
            }
            DropdownMenuItem(text = { Text(entry.label) }, onClick = entry.onClick,
                leadingIcon = entry.icon?.let { { Icon(it, null) } },
                trailingIcon = if (entry.selected && entry.icon == null) ({ Icon(Icons.Outlined.Check, null) }) else null)
        }
    }
}
internal data class FolioNavItem(val label: String, val icon: ImageVector?, val accent: Color, val accessibilityLabel: String = label)
@Composable
internal fun FolioNavigationBar(tabs: List<FolioNavItem>, selected: Int, onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier, height: Dp = 64.dp, labelReveal: Float = 1f) {
    val useGlass = LocalFolioGlassBackdrop.current != null && !LocalReduceTransparency.current
    val navShape = MaterialTheme.shapes.extraLarge
    val barModifier = if (useGlass && navShape is CornerBasedShape) {
        modifier.height(height).folioGlassSurface(
            shape = navShape,
            fallbackSurface = MaterialTheme.colorScheme.surfaceContainer,
        )
    } else {
        modifier.height(height).clip(navShape)
    }
    NavigationBar(
        modifier = barModifier,
        windowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = if (useGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        tabs.forEachIndexed { index, item ->
            NavigationBarItem(
                selected = index == selected,
                onClick = { onSelect(index) },
                modifier = Modifier.semantics { contentDescription = item.accessibilityLabel },
                icon = { item.icon?.let { Icon(it, null) } },
                label = if (labelReveal > .5f) ({ Text(item.label, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }) else null,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = item.accent,
                    selectedTextColor = item.accent,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
@Composable
internal fun FolioOverlay(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit, above: @Composable BoxScope.() -> Unit) {
    Box(modifier) { content(); above() }
}
