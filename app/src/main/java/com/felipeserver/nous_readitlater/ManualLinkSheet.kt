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
import com.felipeserver.nous_readitlater.data.SharedInputParser
import com.felipeserver.nous_readitlater.data.CaptureBatch
import com.felipeserver.nous_readitlater.data.CaptureQueueScheduler
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ManualLinkSheet(onDismiss: () -> Unit, onAccepted: (String) -> Unit) {
    val app = LocalContext.current.applicationContext
    var input by rememberSaveable { mutableStateOf("") }
    var operationId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val validationError = validateManualEntry(input)
    fun changeInput(value: String) {
        if (saving) return
        if (value.trim() != input.trim()) {
            operationId = UUID.randomUUID().toString()
            submitted = false
        }
        input = value
        error = null
    }
    ManualLinkSheetSurface(
        onDismissRequest = { if (!saving) onDismiss() },
        input = input,
        onInputChange = ::changeInput,
        error = error ?: if (input.isNotBlank()) validationError else null,
        saving = saving,
        onPaste = { if (!saving) clipboard.getText()?.text?.let(::changeInput) },
        onSave = {
            val link = input.trim()
            val validationMessage = validateManualEntry(link)
            if (validationMessage != null) { error = validationMessage; return@ManualLinkSheetSurface }
            if (!saving) {
                focus.clearFocus(); saving = true; error = null
                val retry = submitted
                val id = operationId
                submitted = true
                scope.launch {
                    try {
                        if (isBatchEntry(link)) {
                            val count = CaptureQueueScheduler(app).enqueueBatch(link, id)
                            onAccepted(batchCaptureConfirmation(count))
                            return@launch
                        }
                        val outcome = submitManualLink(link, id, retry) { url, key, repeat ->
                            submitDurableCapture(app, url, key, repeat)
                        }
                        when (outcome) {
                            is CaptureOutcome.Saved, CaptureOutcome.Queued -> manualCaptureConfirmation(outcome)?.let(onAccepted)
                            is CaptureOutcome.Rejected -> error = captureFailureGuidance(outcome.code)
                            CaptureOutcome.Failed -> error = "Não foi possível concluir o salvamento. Tente novamente."
                            CaptureOutcome.Cancelled -> {
                                error = "Salvamento cancelado. Você pode enviar o link novamente."
                                operationId = UUID.randomUUID().toString()
                                submitted = false
                            }
                        }
                    } catch (cancel: CancellationException) { throw cancel }
                    catch (_: Exception) { error = "Não foi possível registrar o link. Tente novamente." }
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
internal fun ManualLinkSheetContent(
    input: String,
    onInputChange: (String) -> Unit,
    error: String?,
    saving: Boolean,
    onPaste: () -> Unit,
    onSave: () -> Unit,
) {
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Adicionar links", style = MaterialTheme.typography.headlineSmall, color = FolioPalette.Ink)
        Text("Um link ou até 20 URLs, uma por linha.", style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
        GlassTextField(value = input, onValueChange = onInputChange,
            placeholder = "https://exemplo.com/artigo", modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
            singleLine = false,
            enabled = !saving, error = error != null, accent = FolioPalette.Olive, errorColor = FolioPalette.Clay,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Default),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassTextAction("Colar", onPaste, enabled = !saving, accent = FolioPalette.Olive)
            FolioPrimaryAction(
                onClick = onSave,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                enabled = validateManualEntry(input) == null && !saving,
            ) {
                if (saving) {
                    GlassLoader(size = 28.dp, color = FolioPalette.Olive, label = "Salvando")
                } else {
                    Text(if (isBatchEntry(input)) "Registrar lote" else "Salvar")
                }
            }
        }
    }
}

internal fun isBatchEntry(raw: String): Boolean =
    raw.lineSequence().count { it.isNotBlank() } > 1

internal fun validateManualEntry(raw: String): String? =
    if (isBatchEntry(raw)) {
        try { CaptureBatch.urls(raw); null }
        catch (failure: IllegalArgumentException) { failure.message ?: "Lote inválido." }
    } else validateManualLink(raw.trim())

internal fun batchCaptureConfirmation(count: Int): String =
    if (count == 1) "1 link registrado. Acompanhe em Ajustes > Salvamentos."
    else "$count links registrados. Acompanhe em Ajustes > Salvamentos."

internal fun validateManualLink(value: String): String? {
    if (value.isBlank() || value.any(Char::isWhitespace)) return "Use uma URL individual, sem espaços."
    if (value.toByteArray(Charsets.UTF_8).size > 512 * 1024) return "O link excede o limite de captura."
    val url = SharedInputParser.validatedHttpUrl(value)
        ?: return "Informe uma URL HTTP(S) válida, sem credenciais."
    // The shared parser trims punctuation from prose; reject ambiguous manual
    // URLs rather than silently fetching a different URL.
    if (SharedInputParser.parse(value)?.url != url) return "Informe uma URL individual válida."
    return null
}

internal suspend fun submitManualLink(
    input: String, id: String, retry: Boolean,
    submit: suspend (String, String, Boolean) -> CaptureOutcome,
): CaptureOutcome {
    val link = input.trim()
    require(validateManualLink(link) == null) { "URL inválida." }
    return submit(link, id, retry)
}

internal fun manualCaptureConfirmation(outcome: CaptureOutcome): String? = when (outcome) {
    is CaptureOutcome.Saved -> "Link salvo na biblioteca"
    CaptureOutcome.Queued -> "Link na fila. Acompanhe em Ajustes > Salvamentos."
    CaptureOutcome.Failed, CaptureOutcome.Cancelled, is CaptureOutcome.Rejected -> null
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
