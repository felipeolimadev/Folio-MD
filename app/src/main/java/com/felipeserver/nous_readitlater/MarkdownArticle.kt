package com.felipeserver.nous_readitlater

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import com.mikepenz.markdown.compose.MarkdownElement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.mikepenz.markdown.coil3.Coil3ImageTransformerImpl
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.markdownDimens
import com.mikepenz.markdown.model.markdownAnimations
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.State
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontFamily
import com.nous.designsystem.ui.theme.FrauncesText
import com.nous.designsystem.ui.theme.FrauncesDisplay
import com.nous.designsystem.ui.theme.Outfit
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class MarkdownRenderer(val storedValue: String, val label: String) {
    MIKEPENZ("mikepenz", "Compose MP");

    companion object {
        fun fromStoredValue(value: String): MarkdownRenderer =
            entries.firstOrNull { it.storedValue == value } ?: MIKEPENZ
    }
}

internal enum class ReaderLineSpacing(
    val storedValue: String,
    val label: String,
    val multiplier: Float,
) {
    Compact("compact", "Compacto", 1.38f),
    Comfortable("comfortable", "Confortável", 1.56f),
    Wide("wide", "Amplo", 1.78f);

    companion object {
        fun fromStoredValue(value: String?): ReaderLineSpacing =
            entries.firstOrNull { it.storedValue == value } ?: Comfortable
    }
}

internal fun stripRedundantArticleLead(
    markdown: String,
    articleTitle: String,
    articleAuthor: String?,
): String {
    val lines = markdown.replace("\r\n", "\n").lines()
    if (lines.isEmpty()) return markdown

    val normalizedTitle = normalizeComparisonText(articleTitle)
    val normalizedAuthor = articleAuthor?.let(::normalizeComparisonText).orEmpty()
    val kept = mutableListOf<String>()
    var inLeadZone = true
    var seenSubstantiveParagraph = false
    var removedTitle = false

    var index = 0
    while (index < lines.size) {
        val rawLine = lines[index]
        val trimmed = rawLine.trim()
        if (!inLeadZone) {
            kept.addAll(lines.subList(index, lines.size))
            break
        }
        if (trimmed.isEmpty()) {
            if (kept.isNotEmpty()) kept.add(rawLine)
            index++
            continue
        }
        val nextTrimmed = lines.getOrNull(index + 1)?.trim().orEmpty()
        val isStructuralBreak = trimmed.startsWith("![") ||
            trimmed.startsWith(">") ||
            trimmed.startsWith("```") ||
            trimmed.startsWith("##")
        if (isStructuralBreak) {
            inLeadZone = false
            kept.add(rawLine)
            index++
            continue
        }

        val plainLine = stripMarkdownFormatting(trimmed)
        val normalizedLine = normalizeComparisonText(plainLine)

        // Remove duplicated top H1/title once, before any body paragraph appears.
        val isSetextH1 = nextTrimmed.length >= 3 && nextTrimmed.all { it == '=' }
        val isTitleDuplicate = !removedTitle && !seenSubstantiveParagraph && (
            trimmed.startsWith("# ") ||
                isSetextH1 ||
                (normalizedTitle.isNotBlank() && normalizedLine == normalizedTitle)
            ) && (
            normalizedTitle.isBlank() ||
                normalizedLine == normalizedTitle ||
                normalizedLine.contains(normalizedTitle) ||
                normalizedTitle.contains(normalizedLine)
            )
        if (isTitleDuplicate) {
            removedTitle = true
            index += if (isSetextH1) 2 else 1
            continue
        }

        // Remove redundant CMS byline and publish/update timestamps in the opening lead zone.
        val isByline = isLeadByline(plainLine, normalizedAuthor)
        val isTimestamp = isLeadTimestamp(plainLine)
        if (isByline || isTimestamp) {
            index++
            continue
        }

        seenSubstantiveParagraph = true
        kept.add(rawLine)
        if (plainLine.length > 220 || kept.count { it.isNotBlank() } >= 3) {
            inLeadZone = false
        }
        index++
    }

    return kept.joinToString("\n").trimStart('\n').ifBlank { markdown }
}

private fun normalizeComparisonText(text: String): String =
    text.lowercase()
        .replace(Regex("[\\p{Punct}]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun stripMarkdownFormatting(line: String): String =
    line.replace(Regex("^#+\\s+"), "")
        .replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), "")
        .replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .trim()

private fun isLeadByline(plainLine: String, normalizedAuthor: String): Boolean {
    if (plainLine.length > 90) return false
    val normalized = normalizeComparisonText(plainLine)
    val startsWithBylinePrefix = Regex("^(por|by)\\s+\\p{L}+", RegexOption.IGNORE_CASE).containsMatchIn(plainLine)
    if (startsWithBylinePrefix) return true
    return normalizedAuthor.isNotBlank() && normalized == normalizedAuthor
}

private fun isLeadTimestamp(plainLine: String): Boolean {
    if (plainLine.length > 72) return false
    val cleaned = plainLine.trim().trimStart('•', '-', '*', '|', '·').trim()
    val datePattern = Regex("^\\d{1,2}[./-]\\d{1,2}[./-]\\d{2,4}(\\s+(às|at|-)\\s+\\d{1,2}[:h]\\d{2})?$", RegexOption.IGNORE_CASE)
    val updatePattern = Regex("^(atualizado|publicado|updated|published)(\\s+(em|às|on|at))?\\s+.+$", RegexOption.IGNORE_CASE)
    return datePattern.matches(cleaned) || updatePattern.matches(cleaned)
}

@Composable
internal fun MarkdownArticle(
    markdown: String,
    renderer: MarkdownRenderer,
    modifier: Modifier = Modifier,
    useSerif: Boolean = true,
    fontSizeSp: Int = 17,
    lineSpacing: ReaderLineSpacing = ReaderLineSpacing.Comfortable,
    articleId: String? = null,
    document: ReaderDocument? = null,
    managedDocument: Boolean = false,
    lazyListState: LazyListState? = null,
    focusItem: Int? = null,
    savedHighlightFragments: Map<Int, List<String>> = emptyMap(),
    header: @Composable () -> Unit = {},
    onQuoteSelected: ((String) -> Unit)? = null,
    selectionState: SelectionState? = null,
    onHighlightSelected: ((String) -> Unit)? = null,
    onSpeakSelected: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    var imageViewerUri by rememberSaveable(articleId) { mutableStateOf<String?>(null) }
    val imageTransformer = remember(articleId) {
        FolioArticleImageTransformer { imageViewerUri = it }
    }
    val loadedDocument = if (managedDocument) document else rememberReaderDocument(markdown, articleId)
    val parsed = loadedDocument?.state ?: remember { State.Loading() }
    val colorScheme = MaterialTheme.colorScheme
    val codeSurface = colorScheme.surfaceVariant
    val activeFontFamily = if (useSerif) FrauncesText else Outfit
    val headingFontFamily = if (useSerif) FrauncesDisplay else Outfit
    val clampedFontSize = fontSizeSp.coerceIn(14, 22)
    val computedLineHeight = (clampedFontSize * lineSpacing.multiplier).sp
    val typography = MaterialTheme.typography
    val bodyTypography = remember(typography.bodyLarge, activeFontFamily, clampedFontSize, computedLineHeight, colorScheme.onSurface) { typography.bodyLarge.copy(
        fontFamily = activeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = clampedFontSize.sp,
        lineHeight = computedLineHeight,
        color = colorScheme.onSurface,
    ) }
    val headingOneTypography = remember(typography.headlineLarge, headingFontFamily, clampedFontSize, colorScheme.onSurface) { typography.headlineLarge.copy(
        fontFamily = headingFontFamily,
        fontSize = (clampedFontSize + 9).sp,
        lineHeight = ((clampedFontSize + 9) * 1.28f).sp,
        fontWeight = FontWeight.SemiBold,
        color = colorScheme.onSurface,
    ) }
    val headingTwoTypography = remember(typography.titleLarge, headingFontFamily, clampedFontSize, colorScheme.onSurface) { typography.titleLarge.copy(
        fontFamily = headingFontFamily,
        fontSize = (clampedFontSize + 5).sp,
        lineHeight = ((clampedFontSize + 5) * 1.32f).sp,
        fontWeight = FontWeight.SemiBold,
        color = colorScheme.onSurface,
    ) }
    val headingThreeTypography = remember(typography.titleMedium, headingFontFamily, clampedFontSize, colorScheme.onSurface) { typography.titleMedium.copy(
        fontFamily = headingFontFamily,
        fontSize = (clampedFontSize + 2).sp,
        lineHeight = ((clampedFontSize + 2) * 1.36f).sp,
        fontWeight = FontWeight.SemiBold,
        color = colorScheme.onSurface,
    ) }
    val headingFourTypography = remember(typography.titleSmall, headingFontFamily, clampedFontSize, colorScheme.onSurface) { typography.titleSmall.copy(
        fontFamily = headingFontFamily,
        fontSize = (clampedFontSize + 1).sp,
        lineHeight = ((clampedFontSize + 1) * 1.36f).sp,
        color = colorScheme.onSurface,
    ) }
    val headingFiveTypography = remember(bodyTypography) { bodyTypography.copy(fontWeight = FontWeight.SemiBold) }
    val headingSixTypography = remember(bodyTypography) { bodyTypography.copy(fontWeight = FontWeight.Medium) }

    val readerScope = rememberCoroutineScope()
    val navigation = loadedDocument?.navigation
    val reduceMotion = LocalReduceMotion.current
    val anchorOffset = with(LocalDensity.current) { 76.dp.roundToPx() }
    val safeUriHandler = remember(context, navigation, lazyListState, reduceMotion, anchorOffset) {
        SafeArticleUriHandler(
            openHttpUrl = { rawUrl ->
                val uri = Uri.parse(rawUrl)
                if ((uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) && !uri.host.isNullOrBlank()) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (_: ActivityNotFoundException) {
                        // An unavailable URL handler should not interrupt reading.
                    }
                }
            },
            openInternalAnchor = { fragment ->
                val target = navigation?.itemForAnchor(fragment)
                val state = lazyListState
                if (target != null && state != null) {
                    readerScope.launch {
                        val offset = if (target == 0) 0 else -anchorOffset
                        if (reduceMotion) state.scrollToItem(target, offset)
                        else state.animateScrollToItem(target, offset)
                    }
                }
            },
        )
    }
    CompositionLocalProvider(LocalUriHandler provides safeUriHandler) {
        val selection = selectionState ?: rememberSelectionState()
        val menuModifier = Modifier.appendTextContextMenuComponents {
            fun selectedQuote() = selection.selectedTexts.joinToString("\n") { it.text }.trim()
            if (selection.selectedTexts.any { it.text.isNotBlank() }) {
                onQuoteSelected?.let { action ->
                    item(key = SaveReaderQuoteMenuKey, label = "Salvar como nota") {
                        val quote = selectedQuote()
                        if (quote.isNotBlank()) { close(); selection.clear(); action(quote) }
                    }
                }
                onHighlightSelected?.let { action ->
                    item(key = HighlightReaderQuoteMenuKey, label = "Salvar destaque") {
                        val quote = selectedQuote()
                        if (quote.isNotBlank()) { close(); selection.clear(); action(quote) }
                    }
                }
                onSpeakSelected?.let { action ->
                    item(key = SpeakReaderQuoteMenuKey, label = "Ouvir trecho") {
                        val quote = selectedQuote()
                        if (quote.isNotBlank()) { close(); selection.clear(); action(quote) }
                    }
                }
            }
        }
        val articleContent: @Composable () -> Unit = {
            SelectionContainer(state = selection, modifier = if (selectionState == null) menuModifier else modifier) {
                Markdown(
                    state = parsed,
                    typography = markdownTypography(
                        h1 = headingOneTypography,
                        h2 = headingTwoTypography,
                        h3 = headingThreeTypography,
                        h4 = headingFourTypography,
                        h5 = headingFiveTypography,
                        h6 = headingSixTypography,
                        text = bodyTypography,
                        paragraph = bodyTypography,
                        ordered = bodyTypography,
                        bullet = bodyTypography,
                        list = bodyTypography,
                        table = bodyTypography,
                        quote = bodyTypography.copy(fontStyle = FontStyle.Italic, color = colorScheme.onSurfaceVariant),
                        code = bodyTypography.copy(fontFamily = FontFamily.Monospace, fontSize = (clampedFontSize - 2).sp),
                        textLink = TextLinkStyles(style = SpanStyle(color = colorScheme.primary, textDecoration = TextDecoration.Underline)),
                    ),
                    colors = markdownColor(
                        text = colorScheme.onSurface,
                        codeBackground = codeSurface,
                        inlineCodeBackground = codeSurface,
                        dividerColor = colorScheme.outlineVariant,
                        tableBackground = colorScheme.surfaceVariant,
                    ),
                    padding = markdownPadding(
                        block = 8.dp,
                        listIndent = 16.dp,
                        codeBlock = PaddingValues(12.dp),
                        blockQuote = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ),
                    dimens = markdownDimens(
                        dividerThickness = 1.dp,
                        blockQuoteThickness = 3.dp,
                        tableCellPadding = 10.dp,
                        tableCornerSize = 8.dp,
                        codeBackgroundCornerSize = 8.dp,
                    ),
                    animations = markdownAnimations(animateTextSize = { this }),
                    modifier = (if (lazyListState != null) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                        .testTag("markdown-renderer-mikepenz"),
                    imageTransformer = imageTransformer,
                    success = { state, components, contentModifier ->
                        if (lazyListState == null) {
                            Column(contentModifier) {
                                state.node.children.forEachIndexed { index, node ->
                                    FolioHighlightBlock(index + 1, savedHighlightFragments[index + 1].orEmpty()) {
                                        MarkdownElement(node, components, state.content)
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = contentModifier,
                                state = lazyListState,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                item(key = "reader-header", contentType = "header") { header() }
                                itemsIndexed(
                                    items = state.node.children,
                                    key = { index, node -> "body:$index:${node.startOffset}" },
                                    contentType = { _, node -> node.type },
                                ) { index, node ->
                                    val highlighted = focusItem == index + 1
                                    Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 24.dp)
                                        .then(if (highlighted) Modifier.background(colorScheme.primary.copy(alpha = .20f), RoundedCornerShape(8.dp)) else Modifier)) {
                                        FolioHighlightBlock(index + 1, savedHighlightFragments[index + 1].orEmpty()) {
                                            MarkdownElement(node, components, state.content)
                                        }
                                    }
                                }
                                item(key = "reader-bottom", contentType = "reserve") { Spacer(Modifier.height(108.dp)) }
                            }
                        }
                    },
                    loading = { loadingModifier ->
                        Column(loadingModifier) {
                            if (lazyListState != null) header()
                            Text("Preparando artigo…", modifier = Modifier.padding(24.dp), style = bodyTypography)
                        }
                    },
                    error = { errorModifier ->
                        Column(errorModifier) {
                            if (lazyListState != null) header()
                            Text("Não foi possível interpretar este artigo.", modifier = Modifier.padding(24.dp), style = bodyTypography)
                        }
                    },
                )
            }
        }
        if (selectionState == null) {
            FolioTextContextMenuHost(modifier = modifier, onDismiss = { selection.clear() }, content = articleContent)
        } else {
            FolioDockSelectionHost(selection, content = articleContent)
        }
        imageViewerUri?.let { imageUri ->
            FolioImageViewer(imageUri = imageUri, onDismiss = { imageViewerUri = null })
        }
    }
}

private class FolioArticleImageTransformer(
    private val onImageClick: (String) -> Unit,
) : ImageTransformer by Coil3ImageTransformerImpl {
    @Composable
    override fun transform(link: String): ImageData = Coil3ImageTransformerImpl.transform(link).let {
        it.copy(
            modifier = it.modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Abrir imagem em tela cheia",
                ) { onImageClick(link) }
                .testTag("folio-markdown-image"),
        )
    }
}

internal class SafeArticleUriHandler(
    private val openHttpUrl: (String) -> Unit,
    private val openInternalAnchor: (String) -> Unit,
) : UriHandler {
    override fun openUri(uri: String) {
        val parsed = Uri.parse(uri)
        val isHttp = parsed.scheme.equals("http", true) || parsed.scheme.equals("https", true)
        if (isHttp && parsed.host.equals(ReaderInternalLinks.INTERNAL_HOST, ignoreCase = true) &&
            parsed.query.isNullOrBlank() && parsed.fragment?.isNotBlank() == true &&
            (parsed.path.isNullOrEmpty() || parsed.path == "/")
        ) {
            openInternalAnchor(parsed.fragment.orEmpty())
            return
        }
        if (parsed.scheme.isNullOrBlank() && parsed.authority.isNullOrBlank() &&
            parsed.query.isNullOrBlank() && parsed.path.isNullOrEmpty()
        ) {
            parsed.fragment?.takeIf(String::isNotBlank)?.let(openInternalAnchor)
            return
        }
        if (isHttp && !parsed.host.isNullOrBlank()) {
            openHttpUrl(uri)
        }
    }
}