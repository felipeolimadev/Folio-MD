package com.felipeserver.nous_readitlater

import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val CAPTURE_PAGE_SIZE = 5

@Composable
internal fun FolioCaptureQueueSettings() {
    val context = LocalContext.current.applicationContext
    val dao = remember(context) { ArticleDatabase.get(context).captureQueueDao() }
    val scheduler = remember(context) { CaptureQueueScheduler(context) }
    val count by remember(dao) { dao.observeOutstandingCount() }.collectAsState(initial = 0)
    var expanded by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val maxPage = ((count - 1).coerceAtLeast(0)) / CAPTURE_PAGE_SIZE
    LaunchedEffect(maxPage) { if (page > maxPage) page = maxPage }
    val rows by remember(dao, page, expanded) {
        if (expanded) dao.observeOutstanding(CAPTURE_PAGE_SIZE, page * CAPTURE_PAGE_SIZE)
        else kotlinx.coroutines.flow.flowOf(emptyList<CaptureQueueSummary>())
    }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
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
    )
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
            error?.let { Text(it, color = FolioPalette.Clay, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
