package com.felipeserver.nous_readitlater

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nous.designsystem.ui.glass.GlassChip
import com.nous.designsystem.ui.glass.GlassDialog
import com.nous.designsystem.ui.glass.GlassTextAction
import com.nous.designsystem.ui.glass.GlassTextField
import com.felipeserver.nous_readitlater.data.FolioCollectionEntity
import com.felipeserver.nous_readitlater.data.FolioTagEntity

@Composable
internal fun LibraryFilterSheetContent(
    articles: List<Article>,
    filter: ReadingFilter,
    collections: List<FolioCollectionEntity>,
    tags: List<FolioTagEntity>,
    selectedCollectionIds: Set<String>,
    selectedTagIds: Set<String>,
    onFilterChange: (ReadingFilter) -> Unit,
    onCollectionToggle: (String, Boolean) -> Unit,
    onTagToggle: (String, Boolean) -> Unit,
    onClear: () -> Unit,
    onManage: () -> Unit,
) {
    val selectedChipFill = FolioPalette.Olive.copy(alpha = 0.18f)
    val unreadCount = articles.count { !it.complete }
    val completedCount = articles.count { it.complete }
    Column(
        Modifier.fillMaxWidth()
            .heightIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .background(FolioPalette.Surface)
            .padding(horizontal = 22.dp, vertical = 18.dp)
            .testTag("library-filter-sheet"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Filtros da biblioteca", style = MaterialTheme.typography.headlineSmall, color = FolioPalette.Ink)
        Text(
            "Combine estado, coleções e tags. Dentro de cada grupo, basta corresponder a uma opção.",
            style = MaterialTheme.typography.bodySmall,
            color = FolioPalette.Secondary,
        )

        Text("Estado de leitura", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadingFilter.entries.forEach { option ->
                val count = when (option) {
                    ReadingFilter.All -> articles.size
                    ReadingFilter.Unread -> unreadCount
                    ReadingFilter.Completed -> completedCount
                }
                val isSelected = filter == option
                GlassChip(
                    label = option.label,
                    fill = { if (isSelected) selectedChipFill else Color.Transparent },
                    onClick = { onFilterChange(option) },
                    modifier = Modifier.weight(1f).semantics { this.selected = isSelected }
                        .testTag("library-filter-status-" + option.name.lowercase()),
                ) {
                    Text(
                        option.label + " · " + count,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) FolioPalette.Ink else FolioPalette.Secondary,
                        maxLines = 1,
                    )
                }
            }
        }

        Text("Coleções", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
        if (collections.isEmpty()) {
            Text("Nenhuma coleção criada ainda.", style = MaterialTheme.typography.bodySmall, color = FolioPalette.Tertiary)
        } else {
            collections.forEach { collection ->
                val checked = collection.id in selectedCollectionIds
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        .toggleable(value = checked, role = Role.Checkbox) { onCollectionToggle(collection.id, it) }
                        .testTag("library-filter-collection-" + collection.id),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                    Text(collection.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Ink)
                }
            }
        }

        Text("Tags", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
        if (tags.isEmpty()) {
            Text("Nenhuma tag criada ainda.", style = MaterialTheme.typography.bodySmall, color = FolioPalette.Tertiary)
        } else {
            tags.forEach { tag ->
                val checked = tag.id in selectedTagIds
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        .toggleable(value = checked, role = Role.Checkbox) { onTagToggle(tag.id, it) }
                        .testTag("library-filter-tag-" + tag.id),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
                    Text(tag.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Ink)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassTextAction("Gerenciar coleções e tags", onManage, accent = FolioPalette.Olive)
            GlassTextAction("Limpar filtros", onClear, accent = FolioPalette.Secondary)
        }
    }
}

@Composable
internal fun LibraryLabelManagerSheetContent(
    articleId: String?,
    collections: List<FolioCollectionEntity>,
    tags: List<FolioTagEntity>,
    assignedCollectionIds: Set<String>,
    assignedTagIds: Set<String>,
    errorMessage: String?,
    onClearError: () -> Unit,
    onToggleCollection: (String, Boolean) -> Unit,
    onToggleTag: (String, Boolean) -> Unit,
    onCreateCollection: (String) -> Unit,
    onRenameCollection: (String, String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onCreateTag: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit,
) {
    val selectedChipFill = FolioPalette.Olive.copy(alpha = 0.18f)
    var showCollections by remember { mutableStateOf(true) }
    var newName by remember(showCollections) { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingName by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<PendingLabelDelete?>(null) }
    val title = if (articleId == null) "Organizar biblioteca" else "Organizar artigo"

    Column(
        Modifier.fillMaxWidth()
            .heightIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .background(FolioPalette.Surface)
            .padding(horizontal = 22.dp, vertical = 18.dp)
            .testTag("library-label-manager-sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = FolioPalette.Ink)
        if (articleId != null) {
            Text(
                "Escolha as coleções e tags deste artigo. As alterações são salvas imediatamente.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioPalette.Secondary,
            )
        } else {
            Text(
                "Crie, renomeie ou remova coleções e tags da biblioteca.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioPalette.Secondary,
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(true to "Coleções", false to "Tags").forEach { (isCollection, label) ->
                val isSelected = showCollections == isCollection
                GlassChip(
                    label = label,
                    fill = { if (isSelected) selectedChipFill else Color.Transparent },
                    onClick = {
                        showCollections = isCollection
                        editingId = null
                    },
                    modifier = Modifier.weight(1f).semantics { this.selected = isSelected }
                        .testTag(if (isCollection) "library-manager-collections" else "library-manager-tags"),
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = if (isSelected) FolioPalette.Ink else FolioPalette.Secondary)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassTextField(
                value = newName,
                onValueChange = { newName = it.take(80) },
                placeholder = if (showCollections) "Nova coleção" else "Nova tag",
                modifier = Modifier.weight(1f),
                singleLine = true,
                accent = FolioPalette.Olive,
            )
            GlassTextAction(
                "Criar",
                onClick = {
                    val name = newName.trim()
                    if (name.isNotEmpty()) {
                        if (showCollections) onCreateCollection(name) else onCreateTag(name)
                        newName = ""
                    }
                },
                enabled = newName.isNotBlank(),
                accent = FolioPalette.Olive,
            )
        }

        if (errorMessage != null) {
            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = FolioPalette.Clay)
            GlassTextAction("Fechar aviso", onClearError, accent = FolioPalette.Secondary)
        }

        if (showCollections) {
            if (collections.isEmpty()) {
                Text("Nenhuma coleção criada.", style = MaterialTheme.typography.bodySmall, color = FolioPalette.Tertiary)
            }
            collections.forEach { collection ->
                val checked = collection.id in assignedCollectionIds
                LabelManagerRow(
                    name = collection.name,
                    checked = checked,
                    showAssignment = articleId != null,
                    editing = editingId == collection.id,
                    editingName = editingName,
                    testTag = "library-manager-collection-" + collection.id,
                    onToggle = { onToggleCollection(collection.id, it) },
                    onEdit = { editingId = collection.id; editingName = collection.name },
                    onDelete = { pendingDelete = PendingLabelDelete(collection.id, true, collection.name) },
                    onEditingNameChange = { editingName = it.take(80) },
                    onSave = {
                        val name = editingName.trim()
                        if (name.isNotEmpty()) {
                            onRenameCollection(collection.id, name)
                            editingId = null
                        }
                    },
                    onCancel = { editingId = null },
                )
            }
        } else {
            if (tags.isEmpty()) {
                Text("Nenhuma tag criada.", style = MaterialTheme.typography.bodySmall, color = FolioPalette.Tertiary)
            }
            tags.forEach { tag ->
                val checked = tag.id in assignedTagIds
                LabelManagerRow(
                    name = tag.name,
                    checked = checked,
                    showAssignment = articleId != null,
                    editing = editingId == tag.id,
                    editingName = editingName,
                    testTag = "library-manager-tag-" + tag.id,
                    onToggle = { onToggleTag(tag.id, it) },
                    onEdit = { editingId = tag.id; editingName = tag.name },
                    onDelete = { pendingDelete = PendingLabelDelete(tag.id, false, tag.name) },
                    onEditingNameChange = { editingName = it.take(80) },
                    onSave = {
                        val name = editingName.trim()
                        if (name.isNotEmpty()) {
                            onRenameTag(tag.id, name)
                            editingId = null
                        }
                    },
                    onCancel = { editingId = null },
                )
            }
        }
    }

    pendingDelete?.let { target ->
        GlassDialog(
            onDismiss = { pendingDelete = null },
            title = if (target.isCollection) "Excluir coleção?" else "Excluir tag?",
            confirm = "Excluir",
            onConfirm = {
                if (target.isCollection) onDeleteCollection(target.id) else onDeleteTag(target.id)
                pendingDelete = null
            },
            dismiss = "Cancelar",
            destructive = true,
            destructiveAccent = FolioPalette.Clay,
            confirmInk = MaterialTheme.colorScheme.onPrimary,
        ) {
            Text(
                target.name + " será removida da biblioteca e dos artigos associados. Essa ação não pode ser desfeita.",
                color = FolioPalette.Secondary,
            )
        }
    }
}

@Composable
private fun LabelManagerRow(
    name: String,
    checked: Boolean,
    showAssignment: Boolean,
    editing: Boolean,
    editingName: String,
    testTag: String,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onEditingNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    val assignmentEnabled = showAssignment && !editing
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 2.dp)
            .then(
                if (assignmentEnabled) Modifier.toggleable(
                    value = checked,
                    role = Role.Checkbox,
                    onValueChange = onToggle,
                ) else Modifier,
            )
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (assignmentEnabled) {
            // The row owns the single accessible toggle target; keep the checkbox visual only.
            Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
        }
        if (editing) {
            GlassTextField(
                value = editingName,
                onValueChange = onEditingNameChange,
                placeholder = "Novo nome",
                modifier = Modifier.weight(1f),
                singleLine = true,
                accent = FolioPalette.Olive,
            )
            GlassTextAction("Salvar", onSave, accent = FolioPalette.Olive)
            GlassTextAction("Cancelar", onCancel, accent = FolioPalette.Secondary)
        } else {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Ink)
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "Renomear $name", tint = FolioPalette.Secondary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir $name", tint = FolioPalette.Clay)
            }
        }
    }
}

private data class PendingLabelDelete(val id: String, val isCollection: Boolean, val name: String)
