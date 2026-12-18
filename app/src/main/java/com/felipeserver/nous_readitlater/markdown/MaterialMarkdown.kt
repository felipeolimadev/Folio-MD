package com.felipeserver.nous_readitlater.markdown

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.felipeserver.nous_readitlater.LocalReaderBlockHighlight
import com.felipeserver.nous_readitlater.decorateReaderText
import org.intellij.markdown.MarkdownElementTypes as E
import org.intellij.markdown.MarkdownTokenTypes as T
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes as G
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

internal data class ReaderMarkdownStyle(val body: TextStyle, val headings: List<TextStyle>, val code: TextStyle, val quote: TextStyle)

private fun State.Success.raw(node: ASTNode): String = content.substring(node.startOffset, node.endOffset)
private fun ASTNode.find(type: org.intellij.markdown.IElementType): ASTNode? =
    if (this.type == type) this else children.firstNotNullOfOrNull { it.find(type) }

private fun State.Success.destination(node: ASTNode): String {
    node.find(E.LINK_DESTINATION)?.let { return raw(it).trim().removeSurrounding("<", ">") }
    val label = node.find(E.LINK_LABEL)?.let(::raw)?.trim()?.removeSurrounding("[", "]")
        ?: node.find(E.LINK_TEXT)?.let(::raw)?.trim()?.removeSurrounding("[", "]")
    return label?.let(referenceLinkHandler::find).orEmpty()
}
private fun State.Success.textOfLink(node: ASTNode): String =
    node.find(E.LINK_TEXT)?.let(::raw)?.removeSurrounding("[", "]")
        ?: node.find(E.LINK_LABEL)?.let(::raw)?.removeSurrounding("[", "]")
        ?: raw(node).removeSurrounding("<", ">")

private val delimiters = setOf("*", "**", "_", "__", "~~", "~", "[", "]")
private val headingTypes = listOf(E.ATX_1,E.ATX_2,E.ATX_3,E.ATX_4,E.ATX_5,E.ATX_6)
private val linkTypes = setOf(E.INLINE_LINK,E.FULL_REFERENCE_LINK,E.SHORT_REFERENCE_LINK,E.AUTOLINK)
private fun decode(text: String): String = text.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
    .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'")

/** Detecta um marcador Markdown uniforme (___, ---, ***) com espaços/tabs opcionais; escapes permanecem literais. */
internal fun isHorizontalRuleText(text: String): Boolean {
    val trimmed = text.trim()
    val marker = trimmed.firstOrNull() ?: return false
    if (marker != '_' && marker != '-' && marker != '*') return false

    var count = 0
    val valid = trimmed.all { char ->
        when {
            char == marker -> { count++; true }
            char == ' ' || char == '\t' -> true
            else -> false
        }
    }
    return valid && count >= 3
}

private fun State.Success.inline(
    node: ASTNode,
    linkStyle: TextLinkStyles,
    codeBackground: androidx.compose.ui.graphics.Color,
    openUri: (String) -> Unit,
): AnnotatedString =
    buildAnnotatedString {
        fun appendNode(n: ASTNode, skipDelimiters: Boolean = false) {
            val source = raw(n)
            when {
                n.type in linkTypes || n.type == GFMTokenTypes.GFM_AUTOLINK -> {
                    val url = if (n.type == E.AUTOLINK || n.type == GFMTokenTypes.GFM_AUTOLINK) source.removeSurrounding("<", ">") else destination(n)
                    val title = if (n.type == E.AUTOLINK || n.type == GFMTokenTypes.GFM_AUTOLINK) url else textOfLink(n)
                    if (url.isBlank()) append(decode(title)) else withLink(
                        LinkAnnotation.Url(
                            url,
                            linkStyle,
                            linkInteractionListener = LinkInteractionListener { link ->
                                openUri((link as LinkAnnotation.Url).url)
                            },
                        ),
                    ) {
                        append(decode(title))
                    }
                }
                n.type == E.IMAGE -> Unit
                n.type == E.STRONG -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { n.children.forEach { appendNode(it,true) } }
                n.type == E.EMPH -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { n.children.forEach { appendNode(it,true) } }
                n.type == G.STRIKETHROUGH -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { n.children.forEach { appendNode(it,true) } }
                n.type == E.CODE_SPAN -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)) { append(source.trim('`').trim()) }
                n.type == T.HARD_LINE_BREAK -> append("\n")
                n.type == T.EOL -> append(" ")
                n.type == T.HTML_TAG || n.type == E.LINK_DEFINITION -> Unit
                n.children.isNotEmpty() -> n.children.forEach { appendNode(it, skipDelimiters) }
                skipDelimiters && source in delimiters -> Unit
                else -> append(decode(source))
            }
        }
        appendNode(node)
    }

@Composable
internal fun MaterialMarkdownBlock(node: ASTNode, state: State.Success, styles: ReaderMarkdownStyle, onImageClick: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val linkStyle = TextLinkStyles(style = SpanStyle(color = scheme.primary, textDecoration = TextDecoration.Underline))
    val uriHandler = LocalUriHandler.current
    val marker = LocalReaderBlockHighlight.current
    @Composable fun RenderText(n: ASTNode, style: TextStyle = styles.body, override: String? = null) {
        val text = if (override != null) AnnotatedString(override) else state.inline(n, linkStyle, scheme.surfaceContainerHighest, uriHandler::openUri)
        if (text.isNotBlank()) Text(decorateReaderText(text, marker), style = style, modifier = Modifier.fillMaxWidth())
    }
    @Composable fun RenderImage(n: ASTNode) {
        val url = state.destination(n)
        if (url.isBlank()) return
        Image(painter = rememberAsyncImagePainter(url), contentDescription = state.textOfLink(n),
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp, max = 420.dp)
                .clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClickLabel = "Abrir imagem em tela cheia") { onImageClick(url) }
                .testTag("folio-markdown-image"), contentScale = ContentScale.Fit)
    }
    @Composable fun Render(n: ASTNode) {
        when {
            n.type in headingTypes || n.type == E.SETEXT_1 || n.type == E.SETEXT_2 -> {
                val index = if (n.type == E.SETEXT_1) 0 else if (n.type == E.SETEXT_2) 1 else headingTypes.indexOf(n.type).coerceAtLeast(0)
                val heading = state.raw(n).lineSequence().first().trim()
                    .removePrefix("#").removePrefix("#").removePrefix("#")
                    .removePrefix("#").removePrefix("#").removePrefix("#").trim().trimEnd('#').trim()
                RenderText(n, styles.headings[index], heading)
            }
            n.type == E.PARAGRAPH -> {
                if (isHorizontalRuleText(state.raw(n))) {
                    HorizontalDivider(modifier = Modifier.testTag("folio-markdown-horizontal-rule"))
                } else if (n.find(E.IMAGE) != null) {
                    RenderText(n)
                    fun images(c: ASTNode): List<ASTNode> = if (c.type == E.IMAGE) listOf(c) else c.children.flatMap(::images)
                    images(n).forEach { RenderImage(it) }
                } else RenderText(n)
            }
            n.type == E.IMAGE -> RenderImage(n)
            n.type == E.UNORDERED_LIST || n.type == E.ORDERED_LIST -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                n.children.filter { it.type == E.LIST_ITEM }.forEachIndexed { index, item ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (n.type == E.ORDERED_LIST) "${index+1}." else "•", style = styles.body)
                        Column(Modifier.weight(1f)) {
                            item.children.filter { it.type == E.PARAGRAPH || it.type == E.UNORDERED_LIST || it.type == E.ORDERED_LIST || it.type == E.BLOCK_QUOTE }.forEach { Render(it) }
                        }
                    }
                }
            }
            n.type == E.BLOCK_QUOTE -> Surface(color = scheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    n.children.forEach { child ->
                        when {
                            child.type == T.HORIZONTAL_RULE -> HorizontalDivider(
                                modifier = Modifier.testTag("folio-markdown-horizontal-rule")
                            )
                            child.type == E.PARAGRAPH && isHorizontalRuleText(state.raw(child).trim().dropWhile { it == '>' || it == ' ' || it == '\t' }) -> HorizontalDivider(
                                modifier = Modifier.testTag("folio-markdown-horizontal-rule")
                            )
                            child.type == E.PARAGRAPH || child.type == E.BLOCK_QUOTE -> RenderText(child, styles.quote)
                            else -> Unit
                        }
                    }
                }
            }
            n.type == E.CODE_FENCE || n.type == E.CODE_BLOCK -> Surface(color = scheme.surfaceContainerHighest, shape = MaterialTheme.shapes.medium) {
                val source = state.raw(n)
                val code = if (n.type == E.CODE_FENCE) source.lines().drop(1).dropLastWhile { it.trim().startsWith("```") || it.trim().startsWith("~~~") }.joinToString("\n") else source
                Text(decorateReaderText(AnnotatedString(code), marker), style = styles.code,
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp))
            }
            n.type == G.TABLE -> Surface(color = scheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp)) {
                    n.children.filter { it.type == G.HEADER || it.type == G.ROW }.forEach { row ->
                        Row {
                            row.children.filter { it.type == GFMTokenTypes.CELL }.forEach { cell ->
                                Box(Modifier.widthIn(min = 100.dp, max = 220.dp).padding(8.dp)) {
                                    RenderText(cell, if (row.type == G.HEADER) styles.body.copy(fontWeight = FontWeight.Bold) else styles.body)
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
            n.type == T.HORIZONTAL_RULE -> HorizontalDivider(modifier = Modifier.testTag("folio-markdown-horizontal-rule"))
            n.type == E.LINK_DEFINITION || n.type == T.EOL || n.type == T.WHITE_SPACE -> Unit
            n.type == E.HTML_BLOCK -> Unit
            else -> {
                val raw = state.raw(n)
                if (raw.isNotBlank() && isHorizontalRuleText(raw)) HorizontalDivider(modifier = Modifier.testTag("folio-markdown-horizontal-rule"))
                else if (raw.isNotBlank()) RenderText(n)
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Render(node) }
}
