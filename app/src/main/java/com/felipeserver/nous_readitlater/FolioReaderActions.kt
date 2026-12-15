package com.felipeserver.nous_readitlater

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nous.designsystem.ui.glass.*
import org.json.JSONArray
import java.util.UUID

internal enum class ReaderActionPanel { Index, Notes, Actions }

internal data class ReaderSection(val title: String, val markdown: String)

internal fun readerSections(markdown: String): List<ReaderSection> {
    val result = mutableListOf<ReaderSection>()
    var title = "Início"
    val content = StringBuilder()
    var fenced = false
    fun flush() {
        if (content.isNotBlank()) result.add(ReaderSection(title, content.toString().trim()))
        content.clear()
    }
    markdown.lineSequence().forEach { line ->
        if (line.trimStart().startsWith("```") || line.trimStart().startsWith("~~~")) fenced = !fenced
        val heading = if (!fenced) Regex("^#{1,6}\\s+(.+)$").matchEntire(line.trim()) else null
        if (heading != null) { flush(); title = heading.groupValues[1].trimEnd('#').trim() }
        content.appendLine(line)
    }
    flush()
    return result
}

@Composable
internal fun ReaderActionSheet(
    panel: ReaderActionPanel,
    articleId: String,
    title: String,
    markdown: String,
    url: String?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("folio_reader_notes", Context.MODE_PRIVATE) }
    var notes by remember(articleId) {
        mutableStateOf(runCatching {
            val arr = JSONArray(prefs.getString(articleId, "[]"))
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList()))
    }
    var draft by remember { mutableStateOf("") }
    var section by remember { mutableStateOf<ReaderSection?>(null) }
    var deleteIndex by remember { mutableStateOf<Int?>(null) }
    val sections = remember(markdown) { readerSections(markdown) }
    fun save(values: List<String>) {
        notes = values
        prefs.edit().putString(articleId, JSONArray(values).toString()).apply()
    }
    GlassSheet(onDismiss = onDismiss, title = when(panel) {
        ReaderActionPanel.Index -> section?.title ?: "Índice"
        ReaderActionPanel.Notes -> "Notas"
        ReaderActionPanel.Actions -> "Folio Actions"
    }) {
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when(panel) {
                ReaderActionPanel.Index -> {
                    val chosen = section
                    if (chosen == null) {
                        if (sections.isEmpty()) Text("Nenhuma seção disponível.")
                        sections.forEach { item -> GlassRow(item.title, { section = item }) }
                    } else {
                        GlassTextAction("Voltar ao índice", { section = null }, accent = FolioPalette.Olive)
                        MarkdownArticle(markdown = chosen.markdown, articleId = articleId, renderer = MarkdownRenderer.MIKEPENZ)
                    }
                }
                ReaderActionPanel.Notes -> {
                    Text("Notas neste dispositivo. Copie um trecho do artigo e cole aqui para anotá-lo.", style = MaterialTheme.typography.bodySmall)
                    GlassTextField(draft, { draft = it }, "Nova nota", Modifier.fillMaxWidth(), singleLine = false)
                    GlassTextAction("Salvar nota", { if (draft.isNotBlank()) { save(notes + draft.trim()); draft = "" } }, enabled = draft.isNotBlank(), accent = FolioPalette.Olive)
                    notes.forEachIndexed { index, note ->
                        FolioSettingsCard {
                            Text(note, style = MaterialTheme.typography.bodyMedium)
                            GlassTextAction("Excluir", { deleteIndex = index }, accent = FolioPalette.Clay)
                        }
                    }
                }
                ReaderActionPanel.Actions -> {
                    GlassRow("Compartilhar artigo", {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, title + "\n" + (url ?: markdown))
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Compartilhar artigo")) }
                    }, icon = Icons.Outlined.Share)
                    if (!url.isNullOrBlank()) GlassRow("Abrir original", {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
                    }, icon = Icons.Outlined.OpenInNew)
                }
            }
        }
    }
    deleteIndex?.let { index ->
        GlassDialog(onDismiss = { deleteIndex = null }, title = "Excluir nota?", confirm = "Excluir",
            onConfirm = { save(notes.filterIndexed { i, _ -> i != index }); deleteIndex = null }, dismiss = "Cancelar") {
            Text("Esta nota será removida deste dispositivo.")
        }
    }
}

@Composable
internal fun rememberReaderSpeech(markdown: String): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    var playing by remember(markdown) { mutableStateOf(false) }
    val handler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    DisposableEffect(context, markdown) {
        var disposed = false
        val tts = TextToSpeech(context.applicationContext) { status ->
            handler.post { if (!disposed) ready = status == TextToSpeech.SUCCESS }
        }
        engine = tts
        tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { if (utteranceId == "folio-last") handler.post { if (!disposed) playing = false } }
            @Deprecated("Deprecated in Java") override fun onError(utteranceId: String?) { handler.post { if (!disposed) playing = false } }
        })
        onDispose { disposed = true; ready = false; tts.stop(); tts.shutdown(); engine = null }
    }
    return playing to {
        val tts = engine
        if (playing) { tts?.stop(); playing = false }
        else if (ready && tts != null && markdown.isNotBlank()) {
            val plain = markdown.replace(Regex("!\\[[^]]*]\\([^)]*\\)"), "")
                .replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1").replace(Regex("[#*_\u0060]"), "")
            val chunks = plain.chunked(minOf(2000, TextToSpeech.getMaxSpeechInputLength()))
            playing = chunks.isNotEmpty()
            chunks.forEachIndexed { i, chunk ->
                tts.speak(chunk, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null,
                    if (i == chunks.lastIndex) "folio-last" else "folio-$i")
            }
        } else android.widget.Toast.makeText(context, "Narração indisponível ou inicializando.", android.widget.Toast.LENGTH_SHORT).show()
    }
}
