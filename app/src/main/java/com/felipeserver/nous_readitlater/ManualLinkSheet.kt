package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.*
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.clear
import com.nous.designsystem.ui.theme.Candy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.data.ArticleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.net.URI

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ManualLinkSheet(repository: ArticleRepository, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val validationError = validateManualLink(input.trim())
    ManualLinkSheetSurface(
        onDismissRequest = { if (!saving) onDismiss() },
        input = input,
        onInputChange = { input = it; error = null },
        error = error ?: if (input.isNotBlank()) validationError else null,
        saving = saving,
        onPaste = { clipboard.getText()?.text?.let { input = it; error = null } },
        onSave = {
            val link = input.trim()
            val validationMessage = validateManualLink(link)
            if (validationMessage != null) { error = validationMessage; return@ManualLinkSheetSurface }
            if (!saving) {
                focus.clearFocus(); saving = true; error = null
                scope.launch {
                    try { repository.captureSharedContent(link); onSaved() }
                    catch (cancel: CancellationException) { throw cancel }
                    catch (failure: Exception) { error = failure.message?.takeIf(String::isNotBlank) ?: "Não foi possível salvar. Tente novamente." }
                    finally { saving = false }
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualLinkSheetSurface(
    onDismissRequest: () -> Unit,
    input: String,
    onInputChange: (String) -> Unit,
    error: String?,
    saving: Boolean,
    onPaste: () -> Unit,
    onSave: () -> Unit,
) {
    val focus = LocalFocusManager.current
    GlassSheet(onDismiss = onDismissRequest, dismissible = !saving) {
        ManualLinkSheetContent(input, onInputChange, error, saving, onPaste, onSave)
    }
}

@Composable
private fun ManualLinkSheetContent(
    input: String,
    onInputChange: (String) -> Unit,
    error: String?,
    saving: Boolean,
    onPaste: () -> Unit,
    onSave: () -> Unit,
) {
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Adicionar link", style = MaterialTheme.typography.headlineSmall, color = FolioPalette.Ink)
        Text("URL", style = MaterialTheme.typography.labelMedium, color = FolioPalette.Secondary)
        GlassTextField(value = input, onValueChange = onInputChange,
            placeholder = "https://exemplo.com/artigo", modifier = Modifier.fillMaxWidth(),
            enabled = !saving, error = error != null, accent = FolioPalette.Olive, errorColor = FolioPalette.Clay,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassTextAction("Colar link", onPaste, enabled = !saving, accent = FolioPalette.Olive)
            FolioPrimaryAction(
                onClick = onSave,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                enabled = validateManualLink(input.trim()) == null && !saving,
            ) {
                if (saving) {
                    GlassLoader(size = 28.dp, color = FolioPalette.Olive, label = "Salvando")
                } else {
                    Text("Salvar")
                }
            }
        }
    }
}

private fun validateManualLink(value: String): String? {
    if (value.isBlank() || value.any(Char::isWhitespace)) return "Use uma URL individual, sem espaços."
    return try {
        val uri = URI(value)
        if (uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrBlank()) "Informe uma URL HTTP(S) válida com host." else null
    } catch (_: Exception) { "Informe uma URL HTTP(S) válida com host." }
}

@Preview(name = "Manual link · claro", showBackground = true)
@Composable
private fun ManualLinkSheetLightPreview() {
    FolioTheme(darkTheme = false) {
        Surface(color = FolioPalette.Surface, modifier = Modifier.width(390.dp)) {
            ManualLinkSheetContent("https://exemplo.com/artigo", {}, null, false, {}, {})
        }
    }
}

@Preview(name = "Manual link · escuro", showBackground = true)
@Composable
private fun ManualLinkSheetDarkPreview() {
    FolioTheme(darkTheme = true) {
        Surface(color = FolioPalette.Surface, modifier = Modifier.width(390.dp)) {
            ManualLinkSheetContent("https://exemplo.com/artigo", {}, "Falha temporária. Tente novamente.", false, {}, {})
        }
    }
}
