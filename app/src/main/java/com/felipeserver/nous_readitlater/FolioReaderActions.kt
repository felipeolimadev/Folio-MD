package com.felipeserver.nous_readitlater

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import com.felipeserver.nous_readitlater.ui.components.ReaderFloatingNavigationBar
import com.felipeserver.nous_readitlater.ui.components.ReaderNavigationSearchLabels
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.data.ArticleRepository
import com.felipeserver.nous_readitlater.data.ReaderAnnotationEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

internal enum class ReaderActionPanel { Index, Notes, Search, Speech }

internal class ReaderSearchSession {
    var query by mutableStateOf("")
    var selected by mutableIntStateOf(0)
}

@Composable
internal fun ReaderActionSheet(
    panel: ReaderActionPanel,
    articleId: String,
    title: String,
    navigation: ReaderNavigationContent?,
    currentItem: Int,
    speech: ReaderSpeechState,
    repository: ArticleRepository,
    search: ReaderSearchSession,
    onJump: (Int, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit,
    initialQuote: String? = null,
    onQuoteConsumed: () -> Unit = {},
) {
    val sheetTitle = when (panel) {
        ReaderActionPanel.Index -> "Índice"
        ReaderActionPanel.Notes -> "Anotações"
        ReaderActionPanel.Search -> "Buscar no artigo"
        ReaderActionPanel.Speech -> "Ouvir"
    }
    FolioBottomSheet(onDismiss = onDismiss, title = sheetTitle, subtitle = title) {
        when (panel) {
            ReaderActionPanel.Index -> ReaderIndexContent(navigation, currentItem) { onJump(it, false, true) }
            ReaderActionPanel.Search -> Unit
            ReaderActionPanel.Notes -> ReaderNotesContent(articleId, navigation, repository, initialQuote, onQuoteConsumed) { onJump(it, true, true) }
            ReaderActionPanel.Speech -> ReaderSpeechContent(speech, currentItem)
        }
    }
}

@Composable
internal fun ColumnScope.ReaderIndexContent(navigation: ReaderNavigationContent?, currentItem: Int, onJump: (Int) -> Unit) {
    val headings = navigation?.headings.orEmpty()
    val active = headings.indexOfLast { it.item <= currentItem }
    LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item {
            FolioListItem("Início do artigo", { onJump(0) }, icon = Icons.Outlined.KeyboardArrowUp,
                accent = FolioPalette.Olive, value = if (active < 0) "Atual" else null)
        }
        if (navigation == null) item { Text("Preparando índice…", Modifier.padding(16.dp), color = FolioPalette.Secondary) }
        else if (headings.isEmpty()) item {
            Text("Não foram encontrados títulos de seção identificáveis no conteúdo salvo.",
                Modifier.padding(16.dp), color = FolioPalette.Secondary, style = MaterialTheme.typography.bodyMedium)
        }
        items(headings.size) { index ->
            val heading = headings[index]
            Row(Modifier.fillMaxWidth().padding(start = ((heading.level - 1).coerceIn(0, 5) * 12).dp)
                .folioClick({ onJump(heading.item) }, role = androidx.compose.ui.semantics.Role.Button)
                .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (active == index) Icon(Icons.Outlined.CheckCircle, "Seção atual", tint = FolioPalette.Olive)
                Text(heading.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                    color = if (active == index) FolioPalette.Olive else FolioPalette.Ink)
            }
        }
    }
}

/** Full screen destination layered over the existing reader; retains its scroll/AST. */
@Composable
internal fun ReaderArticleSearchScreen(
    title: String, navigation: ReaderNavigationContent?, search: ReaderSearchSession,
    onJump: (Int, Boolean, Boolean) -> Unit, onDismiss: () -> Unit,
    requestKeyboard: Boolean = true,
) {
    var expanded by remember { mutableStateOf(!requestKeyboard) }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { if (requestKeyboard) { withFrameNanos { }; expanded = true } }
    val dismiss = { keyboard?.hide(); onDismiss() }
    DisposableEffect(keyboard) { onDispose { keyboard?.hide() } }
    val query = search.query
    val matches by produceState<List<ReaderMatch>?>(null, navigation, query) {
        value = null
        if (query.isBlank()) value = emptyList()
        else { delay(120); value = withContext(Dispatchers.Default) { navigation?.search(query).orEmpty() } }
    }
    Box {
        FolioOverlay(
            modifier = Modifier.fillMaxSize(),
            content = { Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) },
            above = {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent() } } }.imePadding().systemBarsPadding()) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FolioIconButton(dismiss, size = 44.dp, label = "Fechar busca no artigo") {
                                Icon(Icons.Outlined.Close, null, tint = androidx.compose.material3.LocalContentColor.current)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Buscar no artigo", style = MaterialTheme.typography.headlineSmall, color = FolioPalette.Ink)
                                Text(title, style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary, maxLines = 2)
                            }
                        }
                        val hits = matches
                        if (query.isBlank()) Text("Digite uma palavra ou frase para encontrar trechos.", color = FolioPalette.Secondary)
                        else if (hits == null || navigation == null) Text("Buscando…", color = FolioPalette.Secondary)
                        else if (hits.isEmpty()) Text("Nenhuma ocorrência encontrada.", color = FolioPalette.Secondary)
                        else {
                            val selected = search.selected.coerceIn(0, hits.lastIndex)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${selected + 1} / ${hits.size}${if (hits.size == 500) "+" else ""}", Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelLarge, color = FolioPalette.Ink)
                                FolioIconButton({ search.selected = (selected - 1 + hits.size) % hits.size }, size = 40.dp,
                                    label = "Ocorrência anterior") { Icon(Icons.Outlined.KeyboardArrowUp, null, tint = androidx.compose.material3.LocalContentColor.current) }
                                FolioIconButton({ search.selected = (selected + 1) % hits.size }, size = 40.dp,
                                    label = "Próxima ocorrência") { Icon(Icons.Outlined.KeyboardArrowDown, null, tint = androidx.compose.material3.LocalContentColor.current) }
                                FolioTextButton("Ir", { keyboard?.hide(); onJump(hits[selected].item, true, true) }, accent = FolioPalette.Olive)
                            }
                        }
                        val results = matches.orEmpty()
                        val listState = rememberLazyListState()
                        LaunchedEffect(search.selected, results) {
                            if (results.isNotEmpty()) listState.scrollToItem(search.selected.coerceIn(0, results.lastIndex))
                        }
                        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(results.size) { index ->
                                val hit = results[index]
                                FolioSettingsCard {
                                    val highlight = FolioPalette.OliveSoft
                                    Text(buildAnnotatedString {
                                        append(hit.text.substring(0, hit.start))
                                        withStyle(SpanStyle(background = highlight, color = FolioPalette.Ink)) { append(hit.text.substring(hit.start, hit.end)) }
                                        append(hit.text.substring(hit.end))
                                    }, color = FolioPalette.Ink, style = MaterialTheme.typography.bodyMedium)
                                    FolioTextButton(if (search.selected == index) "Ir para este trecho · selecionado" else "Ir para este trecho", {
                                        search.selected = index; keyboard?.hide(); onJump(hit.item, true, true)
                                    }, accent = FolioPalette.Olive)
                                }
                            }
                        }
                    }
                    // Exactly the same morphing glass search capsule used by the library dock.
                    ReaderFloatingNavigationBar(
                        items = emptyList(), selectedId = null, compact = false, query = query,
                        searchExpanded = expanded, searchLabels = ReaderNavigationSearchLabels(
                            search = "Buscar no artigo", placeholder = "Palavra ou frase", close = "Fechar busca",
                            clear = "Limpar busca", backToTabs = "Voltar à leitura"),
                        onSelect = {}, onQueryChange = { search.query = it.take(250); search.selected = 0 },
                        onSearchOpen = { expanded = true }, onSearchClose = dismiss, onSearchCollapseToTabs = dismiss,
                        modifier = Modifier.align(Alignment.BottomCenter), onSearchSubmit = { keyboard?.hide() },
                        autoFocusSearch = requestKeyboard, imeAlreadyConsumed = true,
                    )
                }
            },
        )
    }
}

/**
 * Resolve only when the current document has one unambiguous block candidate.
 * The persisted block number is positional and can drift after article reprocessing,
 * so it must never be used to choose between repeated occurrences.
 */
@Suppress("UNUSED_PARAMETER")
internal fun locateQuote(quote: String, block: Int?, navigation: ReaderNavigationContent?): Int? {
    if (quote.isBlank()) return null
    val normalized = quote.replace(Regex("""\s+"""), " ").trim()
    val blocks = navigation?.blocks.orEmpty()
    val candidates = blocks.filter { it.text.contains(normalized, ignoreCase = true) }
    candidates.singleOrNull()?.let { return it.item }
    if (candidates.isNotEmpty() || !quote.contains('\n')) return null
    val firstLine = quote.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: return null
    val spanning = buildList {
        blocks.forEachIndexed { index, block ->
            val text = block.text
            var start = text.indexOf(firstLine, ignoreCase = true)
            while (start >= 0) {
                val joined = buildString {
                    append(text.substring(start))
                    var next = index + 1
                    while (length < normalized.length && next < blocks.size) {
                        append(' ').append(blocks[next++].text)
                    }
                }
                if (joined.startsWith(normalized, ignoreCase = true)) add(block.item)
                start = text.indexOf(firstLine, start + 1, ignoreCase = true)
            }
        }
    }.distinct()
    return spanning.singleOrNull()
}

@Composable
private fun ColumnScope.ReaderNotesContent(
    articleId: String, navigation: ReaderNavigationContent?, repository: ArticleRepository,
    initialQuote: String?, onQuoteConsumed: () -> Unit,
    onJump: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val notes by remember(repository, articleId) { repository.observeAnnotations(articleId) }.collectAsState(emptyList())
    val articleDetails by remember(repository, articleId) { repository.observeArticleDetails(articleId) }.collectAsState(initial = null)
    val context = LocalContext.current
    var quote by remember(articleId) { mutableStateOf(initialQuote.orEmpty()) }
    var editing by remember(articleId) { mutableStateOf(initialQuote != null) }
    val notesListState = rememberLazyListState()
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(editing, initialQuote) {
        if (editing) {
            if (reduceMotion) notesListState.scrollToItem(0) else notesListState.animateScrollToItem(0)
        }
    }
    var draft by remember(articleId) { mutableStateOf("") }
    var editId by remember(articleId) { mutableStateOf<String?>(null) }
    var deletion by remember(articleId) { mutableStateOf<ReaderAnnotationEntity?>(null) }
    var filter by remember(articleId) { mutableIntStateOf(0) }
    var message by remember(articleId) { mutableStateOf<String?>(null) }
    var saving by remember(articleId) { mutableStateOf(false) }
    LaunchedEffect(initialQuote) {
        if (initialQuote != null) { quote = initialQuote; editing = true; onQuoteConsumed() }
    }
    LaunchedEffect(repository, articleId) {
        try { repository.migrateLegacyNotes(articleId) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { message = "Não foi possível migrar as notas antigas; elas continuam preservadas." }
    }
    val filtered = notes.filter { when (filter) { 1 -> it.quote.isNotBlank() && it.note.isBlank(); 2 -> it.note.isNotBlank(); else -> true } }
    LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 16.dp),
        state = notesListState, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Todas", "Destaques", "Notas").forEachIndexed { i, label ->
                    FolioChoice(filter == i, { filter = i }, Modifier.weight(1f)) {
                        Text(label, color = FolioPalette.Ink, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
        if (editing) item {
            FolioSettingsCard {
                Text(if (editId == null) "Salvar como nota" else "Editar anotação",
                    style = MaterialTheme.typography.titleMedium, color = FolioPalette.Ink)
                if (quote.isNotBlank()) Text(quote,
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                    color = FolioPalette.Ink, modifier = Modifier.padding(vertical = 10.dp))
                if (quote.isNotBlank()) ReaderCitationShareAction(
                    enabled = !saving && articleDetails?.article != null,
                    onShare = {
                        val source = articleDetails?.article
                        if (source == null) {
                            message = "A origem do artigo ainda não está disponível."
                        } else if (!shareReaderCitation(context, quote, source.title, source.author, source.url)) {
                            message = "Não foi possível abrir o compartilhamento."
                        } else {
                            message = null
                        }
                    },
                )
                FolioTextField(draft, { draft = it.take(12000) }, "Sua anotação (opcional)", singleLine = false, accent = FolioPalette.Olive)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolioTextButton("Salvar", {
                        saving = true
                        val q = quote.trim(); val n = draft.trim(); val id = editId
                        scope.launch {
                            try {
                                if (q.length > 12000) { message = "Selecione um trecho de até 12.000 caracteres."; return@launch }
                                repository.saveAnnotation(articleId, q, n, locateQuote(q, notes.firstOrNull { it.id == id }?.block, navigation), id)
                                quote = ""; draft = ""; editId = null; editing = false; message = null
                            } catch (cancelled: CancellationException) { throw cancelled }
                            catch (_: Exception) { message = "Não foi possível salvar a anotação." }
                            finally { saving = false }
                        }
                    }, enabled = !saving && (quote.isNotBlank() || draft.isNotBlank()), primary = true, accent = FolioPalette.Olive)
                    FolioTextButton("Cancelar", { quote = ""; draft = ""; editId = null; editing = false })
                }
            }
        }
        if (!editing) item {
            Text("Toque para editar. Mantenha pressionado para ir ao trecho; deslize para excluir.",
                style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary,
                modifier = Modifier.padding(8.dp))
        }
        message?.let { warning -> item { Text(warning, color = FolioPalette.Secondary, style = MaterialTheme.typography.bodySmall) } }
        if (filtered.isEmpty()) item { Text("Nenhuma anotação nesta categoria.", color = FolioPalette.Secondary, modifier = Modifier.padding(8.dp)) }
        items(filtered, key = { it.id }) { note ->
            val anchor = locateQuote(note.quote, note.block, navigation)
            FolioAnnotationCard(
                note = note,
                onOpen = { quote = note.quote; draft = note.note; editId = note.id; editing = true; scope.launch { notesListState.scrollToItem(0) } },
                onJump = anchor?.let { item -> { onJump(item) } },
                onDeleteRequest = { deletion = note },
                anchorUnavailable = note.quote.isNotBlank() && navigation != null && anchor == null,
            )
        }
    }
    deletion?.let { note ->
        FolioAnnotationDeleteDialog(onDismiss = { deletion = null }, onConfirm = {
            deletion = null
            scope.launch {
                try { repository.deleteAnnotation(articleId, note.id) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { message = "Não foi possível excluir a anotação." }
            }
        })
    }
}

@Composable
internal fun FolioAnnotationDeleteDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    FolioAlertDialog(onDismiss = onDismiss, title = "Excluir anotação?", confirm = "Excluir",
        onConfirm = onConfirm, dismiss = "Cancelar", destructive = true) {
        Text("A exclusão também será sincronizada quando o Drive estiver conectado.",
            color = FolioPalette.Secondary)
    }
}

/** Editorial entry: no persistent action buttons. The swipe is a request,
 * never a deletion; cancellation leaves the card and stored annotation intact. */
@Composable
internal fun FolioAnnotationCard(
    note: ReaderAnnotationEntity,
    onOpen: () -> Unit,
    onJump: (() -> Unit)? = null,
    onDeleteRequest: (() -> Unit)? = null,
    articleTitle: String? = null,
    anchorUnavailable: Boolean = false,
) {
    val card: @Composable () -> Unit = {
        FolioCard(
            modifier = Modifier.fillMaxWidth()
                .testTag("annotation-card-${note.id}")
                .folioClick(onClick = onOpen, onLongClick = onJump),
            shape = MaterialTheme.shapes.large, wash = FolioPalette.Surface,

            solidSurface = FolioPalette.Surface,
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                articleTitle?.let { Text(it, color = FolioPalette.Olive, style = MaterialTheme.typography.labelMedium) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(if (note.note.isBlank()) Icons.Outlined.Highlight else Icons.Outlined.EditNote,
                        null, tint = FolioPalette.Olive, modifier = Modifier.size(16.dp))
                    Text(if (note.note.isBlank()) "Destaque" else "Nota",
                        style = MaterialTheme.typography.labelMedium, color = FolioPalette.Secondary)
                }
                if (note.quote.isNotBlank()) Text(note.quote, color = FolioPalette.Ink,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ReaderSerifFont, fontStyle = FontStyle.Normal))
                if (anchorUnavailable) Text(
                    "Trecho não localizado com segurança. A anotação foi preservada.",
                    color = FolioPalette.Clay,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (note.note.isNotBlank()) Text(note.note, color = FolioPalette.Secondary,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    if (onDeleteRequest == null) {
        card()
        return
    }
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.semantics {
            customActions = buildList {
                add(CustomAccessibilityAction("Excluir anotação") { onDeleteRequest(); true })
                onJump?.let { jump -> add(CustomAccessibilityAction("Ir ao trecho") { jump(); true }) }
            }
        },
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                scope.launch { state.snapTo(SwipeToDismissBoxValue.Settled); onDeleteRequest() }
            }
        },
        backgroundContent = {
            Box(Modifier.fillMaxSize().padding(end = 16.dp), contentAlignment = Alignment.CenterEnd) {
                if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart && state.progress > .01f) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, null, tint = FolioPalette.Clay)
                        Text("Excluir", color = FolioPalette.Clay, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
    ) { card() }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Anotação sem âncora · claro", showBackground = true, widthDp = 393)
@Composable
private fun FolioAnnotationUnresolvedLightPreview() {
    FolioTheme(darkTheme = false, reduceMotion = true) {
        androidx.compose.material3.Surface(color = FolioPalette.Canvas) {
            FolioAnnotationCard(
                ReaderAnnotationEntity("sample", "unresolved", "A quotation that moved after the article changed.", "A note remains safe.", 1, 0),
                onOpen = {}, anchorUnavailable = true,
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Anotação sem âncora · escuro", showBackground = true, widthDp = 393, uiMode = 32)
@Composable
private fun FolioAnnotationUnresolvedDarkPreview() {
    FolioTheme(darkTheme = true, reduceMotion = true) {
        androidx.compose.material3.Surface(color = FolioPalette.Canvas) {
            FolioAnnotationCard(
                ReaderAnnotationEntity("sample", "unresolved", "A quotation that moved after the article changed.", "A note remains safe.", 1, 0),
                onOpen = {}, anchorUnavailable = true,
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Anotações — editorial", showBackground = true, widthDp = 393)
@Composable
private fun FolioAnnotationCardPreview() {
    FolioTheme(darkTheme = androidx.compose.foundation.isSystemInDarkTheme(), reduceMotion = true) {
        FolioAnnotationCard(ReaderAnnotationEntity("sample", "preview", "A thought worth saving.", "", 1, 0),
            onOpen = {}, onJump = {}, onDeleteRequest = {})
    }
}

@Composable
private fun ColumnScope.ReaderSpeechContent(speech: ReaderSpeechState, currentItem: Int) {
    var settings by remember { mutableStateOf(false) }
    var chooseLanguage by remember { mutableStateOf(false) }
    var chooseVoice by remember { mutableStateOf(false) }
    val locale = LocalLocale.current.platformLocale
    fun languageLabel(tag: String?) = tag?.let { Locale.forLanguageTag(it).getDisplayName(locale) } ?: "Não identificado"
    LaunchedEffect(speech, speech.total) { speech.startNear(currentItem) }
    LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            FolioSettingsCard {
                Text(if (speech.detecting) "Identificando idioma…" else languageLabel(speech.effectiveLanguage),
                    style = MaterialTheme.typography.titleMedium, color = FolioPalette.Ink)
                Text(if (speech.language.isBlank()) "Idioma automático" else "Idioma escolhido para este artigo",
                    style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                Text(speech.excerpt.take(300), style = MaterialTheme.typography.bodyMedium,
                    color = FolioPalette.Ink, modifier = Modifier.padding(vertical = 12.dp), maxLines = 5)
                if (speech.total > 1) FolioSlider(speech.position.toFloat(), { speech.seek(it.toInt()) },
                    range = 0f..(speech.total - 1).toFloat(), accent = FolioPalette.Olive)
                Text(if (speech.total > 0) "Trecho ${speech.position + 1} de ${speech.total}" else "Preparando narração…",
                    color = FolioPalette.Secondary, style = MaterialTheme.typography.labelMedium)
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically) {
                    FolioIconButton({ speech.skip(-1) }, size = 48.dp, label = "Trecho anterior") { Icon(Icons.Outlined.SkipPrevious, null, tint = androidx.compose.material3.LocalContentColor.current) }
                    FolioIconButton({ speech.toggle() }, size = 60.dp, tint = FolioPalette.Olive,
                        label = if (speech.playing) "Pausar" else "Reproduzir") {
                        Icon(if (speech.playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, tint = androidx.compose.material3.LocalContentColor.current)
                    }
                    FolioIconButton({ speech.skip(1) }, size = 48.dp, label = "Próximo trecho") { Icon(Icons.Outlined.SkipNext, null, tint = androidx.compose.material3.LocalContentColor.current) }
                }
                if (!speech.ready) Text("Inicializando o motor de voz…", color = FolioPalette.Secondary, style = MaterialTheme.typography.bodySmall)
                speech.error?.let { Text(it, color = FolioPalette.Clay, style = MaterialTheme.typography.bodySmall) }
                FolioListItem("Configurações de voz", { settings = !settings }, icon = Icons.Outlined.Settings,
                    accent = FolioPalette.Olive, value = if (settings) "Fechar" else "Abrir")
            }
        }
        if (settings || (speech.ready && !speech.detecting && speech.effectiveLanguage == null)) {
            item {
                FolioSettingsCard {
                    FolioListItem("Idioma", { chooseLanguage = !chooseLanguage; chooseVoice = false }, icon = Icons.Outlined.Language,
                        value = languageLabel(speech.effectiveLanguage), accent = FolioPalette.Olive)
                    FolioListItem("Voz", { chooseVoice = !chooseVoice; chooseLanguage = false }, value = if (speech.voiceName.isBlank()) "Automática" else "Personalizada", accent = FolioPalette.Olive)
                    Text("Velocidade · ${String.format(locale, "%.2f", speech.speed)}×", color = FolioPalette.Ink)
                    FolioSlider(speech.speed, speech::changeSpeed, range = .5f..2f, accent = FolioPalette.Olive)
                    Spacer(Modifier.height(12.dp))
                    Text("Tonalidade · ${String.format(locale, "%.2f", speech.pitch)}", color = FolioPalette.Ink)
                    FolioSlider(speech.pitch, speech::changePitch, range = .7f..1.3f, accent = FolioPalette.Olive)
                    FolioListItem("Acompanhar texto", { speech.follow = !speech.follow }, trailing = {
                        FolioSwitch(speech.follow, { speech.follow = it }, accent = FolioPalette.Olive)
                    })
                    FolioListItem("Temporizador", {
                        val options = listOf(0, 15, 30, 60)
                        speech.sleep(options[(options.indexOf(speech.sleepMinutes) + 1) % options.size])
                    }, icon = Icons.Outlined.Timer, value = if (speech.sleepMinutes == 0) "Desligado" else "${speech.sleepMinutes} min", accent = FolioPalette.Olive)
                }
            }
            if (chooseLanguage) {
                item { FolioListItem("Detectar automaticamente", { speech.chooseLanguage(""); chooseLanguage = false },
                    value = if (speech.language.isBlank()) "Atual" else null, accent = FolioPalette.Olive) }
                items(speech.languages) { tag ->
                    FolioListItem(languageLabel(tag), { speech.chooseLanguage(tag); chooseLanguage = false },
                        value = if (speech.language == tag) "Atual" else null, accent = FolioPalette.Olive)
                }
            }
            if (chooseVoice) {
                item { FolioListItem("Voz automática", { speech.chooseVoice(""); chooseVoice = false }, value = if (speech.voiceName.isBlank()) "Atual" else null) }
                items(speech.matchingVoices, key = { it.name }) { voice ->
                    FolioListItem(voice.name, { speech.chooseVoice(voice.name); chooseVoice = false },
                        value = if (voice.isNetworkConnectionRequired) "Online" else "Offline", accent = FolioPalette.Olive)
                }
            }
        }
    }
}


@Composable
internal fun LibraryAnnotationsScreen(repository: ArticleRepository, articles: List<Article>,
    listState: LazyListState, statusBarInset: Dp, onOpen: (Article) -> Unit) {
    val notes by remember(repository) { repository.observeAllAnnotations() }.collectAsState(emptyList())
    val titles = remember(articles) { articles.associateBy { it.id } }
    LaunchedEffect(repository, titles.keys) {
        titles.keys.forEach {
            try { repository.migrateLegacyNotes(it) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Old preferences remain intact; opening the article permits retry. */ }
        }
    }
    val scope = rememberCoroutineScope()
    var deletion by remember { mutableStateOf<ReaderAnnotationEntity?>(null) }
    var error by remember { mutableStateOf(false) }
    LibraryAnnotationsContent(notes, articles, listState, statusBarInset, onOpen, onDeleteRequest = { deletion = it })
    deletion?.let { note ->
        FolioAnnotationDeleteDialog(onDismiss = { deletion = null }, onConfirm = {
            deletion = null
            scope.launch {
                try { repository.deleteAnnotation(note.articleId, note.id) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { error = true }
            }
        })
    }
    if (error) FolioAlertDialog(onDismiss = { error = false }, title = "Não foi possível excluir a anotação",
        confirm = "Fechar", onConfirm = { error = false }) {}
}

@Composable
internal fun LibraryAnnotationsContent(notes: List<ReaderAnnotationEntity>, articles: List<Article>,
    listState: LazyListState, statusBarInset: Dp, onOpen: (Article) -> Unit,
    onDeleteRequest: ((ReaderAnnotationEntity) -> Unit)? = null) {
    val titles = remember(articles) { articles.associateBy { it.id } }
    var query by remember { mutableStateOf("") }
    val filtered = remember(notes, query, titles) {
        notes.filter { note -> titles.containsKey(note.articleId) &&
            (query.isBlank() || listOf(note.quote, note.note, titles[note.articleId]?.title.orEmpty()).any { it.contains(query, ignoreCase = true) }) }
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = statusBarInset + 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            FolioTextField(
                query,
                { query = it },
                "Buscar nas anotações",
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (filtered.isEmpty()) item {
            val noNotesYet = notes.isEmpty() && query.isBlank()
            FolioEmptyState(
                title = if (noNotesYet) "Suas notas começam com uma seleção" else "Nenhuma anotação encontrada",
                message = if (noNotesYet) {
                    "No leitor, selecione um trecho e escolha Nota para guardar uma passagem importante."
                } else {
                    "Tente outro termo ou procure pelo título do artigo."
                },
                icon = Icons.Outlined.EditNote,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        items(filtered, key = { it.articleId + ":" + it.id }) { note ->
            FolioAnnotationCard(note, onOpen = { titles[note.articleId]?.let(onOpen) },
                articleTitle = titles[note.articleId]?.title,
                onDeleteRequest = onDeleteRequest?.let { request -> { request(note) } })
        }
    }
}
