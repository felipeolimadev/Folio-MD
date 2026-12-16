package com.felipeserver.nous_readitlater

import androidx.compose.foundation.background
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
import androidx.compose.ui.tooling.preview.Preview
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.sync.OfflineMediaScheduler
import com.felipeserver.nous_readitlater.sync.OfflineMediaSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private const val OFFLINE_MEDIA_PAGE_SIZE = 5

@Composable
internal fun FolioOfflineMediaSettings() {
    val context = LocalContext.current.applicationContext
    val dao = remember(context) { ArticleDatabase.get(context).offlineMediaDao() }
    val scheduler = remember(context) { OfflineMediaScheduler(context) }
    val partial by remember(dao) { dao.observePartialCount() }.collectAsState(initial = 0)
    val pending by remember(dao) { dao.observePendingCount() }.collectAsState(initial = 0)
    var expanded by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val maxPage = (partial - 1).coerceAtLeast(0) / OFFLINE_MEDIA_PAGE_SIZE
    LaunchedEffect(maxPage) { if (page > maxPage) page = maxPage }
    val rows by remember(dao, expanded, page) {
        if (expanded) dao.observePartial(OFFLINE_MEDIA_PAGE_SIZE, page * OFFLINE_MEDIA_PAGE_SIZE)
        else flowOf(emptyList<OfflineMediaSummary>())
    }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(emptySet<String>()) }
    var message by remember { mutableStateOf<String?>(null) }
    FolioOfflineMediaPanel(partial, pending, rows, expanded, page, busy, message,
        onToggle = { expanded = !expanded },
        onPrevious = { if (page > 0) page-- },
        onNext = { if (page < maxPage) page++ },
        onRetry = { id ->
            if (id !in busy) {
                busy = busy + id
                message = null
                scope.launch {
                    try {
                        message = if (scheduler.retryPartial(id))
                            "Recuperação registrada. Aguarde uma rede não tarifada."
                        else "A recuperação anterior ainda está encerrando ou já foi registrada."
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        message = "Não foi possível registrar a recuperação. Tente novamente."
                    } finally { busy = busy - id }
                }
            }
        })
}

@Composable
internal fun FolioOfflineMediaPanel(
    partial: Int,
    pending: Int,
    rows: List<OfflineMediaSummary>,
    expanded: Boolean,
    page: Int,
    busy: Set<String> = emptySet(),
    message: String? = null,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: (String) -> Unit,
) {
    FolioSettingsCard {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Imagens offline", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
            Text("Recupere imagens faltantes sem baixar novamente o artigo. Os downloads usam redes não tarifadas.",
                style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Secondary)
            Text("$partial com mídia parcial · $pending na fila",
                style = MaterialTheme.typography.labelMedium, color = FolioPalette.Secondary)
            FolioPrimaryAction(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
                Text(if (expanded) "Ocultar imagens faltantes" else "Ver imagens faltantes")
            }
            if (expanded) {
                if (partial == 0) Text("Nenhuma recuperação parcial registrada.",
                    style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                rows.forEach { item -> key(item.articleId) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.title.ifBlank { "Artigo salvo" }, style = MaterialTheme.typography.titleMedium,
                            color = FolioPalette.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(if (item.eligible > 0) "${item.present} de ${item.eligible} imagens elegíveis disponíveis"
                            else "Disponibilidade ainda não verificada",
                            style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                        FolioSecondaryAction(onClick = { onRetry(item.articleId) },
                            modifier = Modifier.fillMaxWidth(), enabled = item.articleId !in busy) {
                            Text(if (item.articleId in busy) "Registrando…" else "Recuperar imagens",
                                color = FolioPalette.Ink)
                        }
                    }
                } }
                if (partial > OFFLINE_MEDIA_PAGE_SIZE) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        FolioPrimaryAction(onClick = onPrevious, enabled = page > 0, modifier = Modifier.weight(1f)) { Text("Anterior") }
                        Text("${page + 1}/${(partial - 1) / OFFLINE_MEDIA_PAGE_SIZE + 1}",
                            style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                        FolioPrimaryAction(onClick = onNext, enabled = (page + 1) * OFFLINE_MEDIA_PAGE_SIZE < partial,
                            modifier = Modifier.weight(1f)) { Text("Próxima") }
                    }
                }
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary) }
        }
    }
}

@Preview(name = "Imagens offline — recuperação", widthDp = 393, heightDp = 700)
@Composable
private fun FolioOfflineMediaPreview() {
    FolioTheme(darkTheme = false, reduceMotion = true, reduceTransparency = true) {
        Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).padding(20.dp)) {
            FolioOfflineMediaPanel(1, 2, listOf(OfflineMediaSummary("preview", "Um artigo salvo para ler depois", 6, 3)),
                true, 0, onToggle = {}, onPrevious = {}, onNext = {}, onRetry = {})
        }
    }
}
