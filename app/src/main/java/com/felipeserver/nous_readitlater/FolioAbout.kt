package com.felipeserver.nous_readitlater

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.nous.designsystem.ui.glass.GlassRow
import com.nous.designsystem.ui.glass.GlassSheet
import com.nous.designsystem.ui.glass.GlassTextAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val CREDIT_ASSET_ROOT = "folio_credits"

private data class CreditEntry(
    val title: String,
    val authors: String,
    val license: String,
    val file: String,
    val source: String,
)

private fun readCredits(text: String): List<CreditEntry> = text.lineSequence()
    .filter(String::isNotBlank)
    .map { line ->
        val columns = line.split('\t')
        require(columns.size == 5)
        require(columns[3].matches(Regex("[A-Za-z0-9_.-]+")) && columns[3] !in setOf(".", ".."))
        CreditEntry(columns[0], columns[1], columns[2], columns[3], columns[4])
    }
    .toList()

/** The selected notice is loaded only on demand. No network or WebView is needed. */
@Composable
internal fun FolioCreditsSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var selected by remember { mutableStateOf<CreditEntry?>(null) }
    val entries by produceState<List<CreditEntry>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("$CREDIT_ASSET_ROOT/index.tsv").bufferedReader().use {
                    readCredits(it.readText())
                }
            }.getOrDefault(emptyList())
        }
    }
    val entry = selected
    GlassSheet(onDismiss = onDismiss, title = if (entry == null) "Licenças e créditos" else "Licença",
        subtitle = if (entry == null) "Bibliotecas, código e recursos de terceiros" else entry.title) {
        if (entry == null) {
            val list = entries
            if (list == null) Text("Carregando créditos…", Modifier.padding(16.dp))
            else if (list.isEmpty()) Text("Não foi possível carregar os créditos.", Modifier.padding(16.dp))
            else LazyColumn(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list) { credit ->
                    Column {
                        GlassRow(credit.title, { selected = credit })
                        Text(credit.authors + " · " + credit.license,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 18.dp))
                    }
                }
            }
        } else {
            GlassTextAction("Voltar à lista", { selected = null }, Modifier.fillMaxWidth())
            GlassTextAction("Projeto ou fonte oficial", {
                if (entry.source.startsWith("https://")) runCatching { uriHandler.openUri(entry.source) }
            }, Modifier.fillMaxWidth())
            key(entry.file) {
                val lines by produceState<List<String>?>(null, entry.file, context) {
                    value = withContext(Dispatchers.IO) {
                        runCatching {
                            context.assets.open("$CREDIT_ASSET_ROOT/${entry.file}").bufferedReader().use { input ->
                                // Bounded chunks avoid measuring a huge SDK notice in one Text.
                                input.readLines().chunked(24).map { it.joinToString("\n") }
                            }
                        }.getOrElse { listOf("Não foi possível carregar o texto da licença.") }
                    }
                }
                val chunks = lines
                if (chunks == null) Text("Carregando licença…", Modifier.padding(16.dp))
                else LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 18.dp)) {
                    item {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        Text(entry.authors + " · " + entry.license,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 12.dp))
                    }
                    items(chunks) { chunk ->
                        SelectionContainer {
                            Text(chunk, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FolioAboutCard() {
    var showCredits by remember { mutableStateOf(false) }
    FolioSettingsCard {
        Text("Sobre", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
        Text("Folio by NOUS · ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Secondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        GlassRow("Licenças e créditos", { showCredits = true })
    }
    if (showCredits && !LocalInspectionMode.current) FolioCreditsSheet { showCredits = false }
}
