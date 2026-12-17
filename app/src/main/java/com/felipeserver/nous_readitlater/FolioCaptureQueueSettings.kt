package com.felipeserver.nous_readitlater

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import com.nous.designsystem.ui.glass.GlassToggle
import com.felipeserver.nous_readitlater.data.CaptureFailureAlerts
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.data.CaptureQueueScheduler
import com.felipeserver.nous_readitlater.data.CaptureQueueSummary
import com.felipeserver.nous_readitlater.data.CaptureStage
import com.felipeserver.nous_readitlater.data.CaptureFailureCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val CAPTURE_PAGE_SIZE = 5

@Composable
internal fun FolioCaptureQueueSettings(queueOpenRequest: Int = 0) {
    val context = LocalContext.current.applicationContext
    val dao = remember(context) { ArticleDatabase.get(context).captureQueueDao() }
    val scheduler = remember(context) { CaptureQueueScheduler(context) }
    val count by remember(dao) { dao.observeOutstandingCount() }.collectAsState(initial = 0)
    var expanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(queueOpenRequest) { if (queueOpenRequest > 0) expanded = true }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val maxPage = ((count - 1).coerceAtLeast(0)) / CAPTURE_PAGE_SIZE
    LaunchedEffect(maxPage) { if (page > maxPage) page = maxPage }
    val rows by remember(dao, page, expanded) {
        if (expanded) dao.observeOutstanding(CAPTURE_PAGE_SIZE, page * CAPTURE_PAGE_SIZE)
        else kotlinx.coroutines.flow.flowOf(emptyList<CaptureQueueSummary>())
    }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("nous_preferences", android.content.Context.MODE_PRIVATE) }
    var effectStyle by remember { mutableStateOf(FolioCaptureEffectStyle.parse(prefs.getString(CAPTURE_EFFECT_STYLE_KEY, null))) }
    FolioCaptureEffectsPicker(effectStyle) {
        effectStyle = it
        prefs.edit().putString(CAPTURE_EFFECT_STYLE_KEY, it.name).apply()
    }
    var alertsEnabled by remember { mutableStateOf(CaptureFailureAlerts.enabled(context) && CaptureFailureAlerts.hasPermission(context)) }
    var permissionDenied by remember { mutableStateOf(false) }
    fun setAlerts(value: Boolean) {
        alertsEnabled = value
        CaptureFailureAlerts.setEnabled(context, value)
        scope.launch { CaptureFailureAlerts.refresh(context, force = value) }
    }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        setAlerts(granted)
    }
    var busy by remember { mutableStateOf(emptySet<String>()) }
    var error by remember { mutableStateOf<String?>(null) }
    fun action(id: String, retry: Boolean) {
        if (id in busy) return
        busy = busy + id
        error = null
        scope.launch {
            try {
                if (retry) scheduler.retry(id) else scheduler.cancel(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Não foi possível concluir a ação. Tente novamente."
            } finally {
                busy = busy - id
            }
        }
    }
    FolioCaptureQueuePanel(count, rows, expanded, page, busy, error,
        onToggle = { expanded = !expanded },
        onPrevious = { if (page > 0) page-- },
        onNext = { if (page < maxPage) page++ },
        onRetry = { action(it, true) },
        onCancel = { action(it, false) },
        alertsEnabled = alertsEnabled,
        onAlertsChange = { value ->
            if (value && Build.VERSION.SDK_INT >= 33 && !CaptureFailureAlerts.hasPermission(context)) {
                requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                permissionDenied = false
                setAlerts(value)
            }
        },
        permissionDenied = permissionDenied,
    )
    FolioOfflineMediaSettings()
}

@Composable
internal fun FolioCaptureQueuePanel(
    count: Int,
    rows: List<CaptureQueueSummary>,
    expanded: Boolean,
    page: Int,
    busy: Set<String> = emptySet(),
    error: String? = null,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit,
    alertsEnabled: Boolean = false,
    onAlertsChange: ((Boolean) -> Unit)? = null,
    permissionDenied: Boolean = false,
) {
    var confirm by rememberSaveable { mutableStateOf<String?>(null) }
    FolioSettingsCard {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Salvamentos", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
            Text(if (count == 0) "Nenhuma captura pendente." else if (count == 1) "1 captura não concluída." else "$count capturas não concluídas.",
                style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Secondary)
            FolioPrimaryAction(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
                Text(if (expanded) "Ocultar fila" else "Ver fila de salvamento")
            }
            if (expanded) {
                rows.forEach { item -> key(item.id) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.preview.trim().ifBlank { "Conteúdo compartilhado" },
                            style = MaterialTheme.typography.titleMedium, color = FolioPalette.Ink,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(when (item.status) {
                            "failed" -> "Falha no salvamento"
                            "pending" -> "Na fila"
                            else -> CaptureStage.fromStatus(item.status)?.label ?: "Processando"
                        }, style = MaterialTheme.typography.bodySmall,
                            color = if (item.status == "failed") FolioPalette.Clay else FolioPalette.Secondary)
                        if (item.status == "failed") {
                            CaptureFailureCode.fromStored(item.failureCode)?.let { code ->
                                Text(captureFailureGuidance(code), style = MaterialTheme.typography.bodySmall,
                                    color = FolioPalette.Secondary)
                            }
                        }
                        if (confirm == item.id) {
                            Text("Descartar esta solicitação? Artigos já salvos não serão apagados.",
                                style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FolioSecondaryAction(onClick = { confirm = null }, modifier = Modifier.weight(1f)) { Text("Voltar", color = FolioPalette.Ink) }
                                FolioPrimaryAction(onClick = { confirm = null; onCancel(item.id) },
                                    modifier = Modifier.weight(1f), enabled = item.id !in busy) { Text("Descartar") }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (item.status == "failed") FolioPrimaryAction(onClick = { onRetry(item.id) },
                                    modifier = Modifier.weight(1f), enabled = item.id !in busy) { Text("Repetir") }
                                FolioSecondaryAction(onClick = { confirm = item.id }, modifier = Modifier.weight(1f),
                                    enabled = item.id !in busy) { Text("Cancelar", color = if (item.id in busy) FolioPalette.Secondary else FolioPalette.Ink) }
                            }
                        }
                    }
                } }
                if (count > CAPTURE_PAGE_SIZE) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        FolioPrimaryAction(onClick = onPrevious, enabled = page > 0, modifier = Modifier.weight(1f)) { Text("Anterior") }
                        Text("${page + 1}/${((count - 1).coerceAtLeast(0) / CAPTURE_PAGE_SIZE) + 1}",
                            style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                        FolioPrimaryAction(onClick = onNext, enabled = (page + 1) * CAPTURE_PAGE_SIZE < count,
                            modifier = Modifier.weight(1f)) { Text("Próxima") }
                    }
                }
            }
            if (onAlertsChange != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Avisos de falha", style = MaterialTheme.typography.titleMedium, color = FolioPalette.Ink)
                        Text("Notificação discreta quando uma captura precisa de atenção.",
                            style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                    }
                    GlassToggle(alertsEnabled, onAlertsChange,
                        modifier = Modifier.semantics { contentDescription = "Avisos de falha" },
                        accent = FolioPalette.Olive)
                }
                if (permissionDenied) Text("Permissão não concedida. Você pode ativá-la nos ajustes do Android.",
                    style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
            }
            error?.let { Text(it, color = FolioPalette.Clay, style = MaterialTheme.typography.bodySmall) }
        }
    }
}


@Composable
internal fun FolioCaptureEffectsPicker(
    selected: FolioCaptureEffectStyle,
    onSelect: (FolioCaptureEffectStyle) -> Unit,
) {
    FolioSettingsCard {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Animação de salvamento", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FolioCaptureEffectStyle.entries.forEach { style ->
                    FolioChoice(selected = selected == style, onClick = { onSelect(style) },
                        modifier = Modifier.weight(1f).semantics {
                            this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = selected == style
                        }) {
                        Text(style.label, color = FolioPalette.Ink)
                    }
                }
            }
            Text(if (selected == FolioCaptureEffectStyle.Reference)
                "Efeitos originais, com a onda completa de confirmação."
                else "Efeitos mais sutis e confirmação compacta.",
                style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
        }
    }
}
