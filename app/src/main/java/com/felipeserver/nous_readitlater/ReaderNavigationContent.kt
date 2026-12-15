package com.felipeserver.nous_readitlater

import com.mikepenz.markdown.model.State
import org.intellij.markdown.MarkdownElementTypes as E
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.MarkdownTokenTypes.Companion.HORIZONTAL_RULE

internal data class ReaderHeading(val item: Int, val level: Int, val title: String)
internal data class ReaderTextBlock(val item: Int, val text: String)
internal data class ReaderMatch(val item: Int, val text: String, val start: Int, val end: Int)

internal data class ReaderNavigationContent(
    val headings: List<ReaderHeading>,
    val blocks: List<ReaderTextBlock>,
) {
    fun search(query: String, limit: Int = 500): List<ReaderMatch> {
        val term = query.trim()
        if (term.isEmpty()) return emptyList()
        return buildList {
            for (block in blocks) {
                var from = 0
                while (from < block.text.length && size < limit) {
                    val at = block.text.indexOf(term, from, ignoreCase = true)
                    if (at < 0) break
                    val end = at + term.length
                    val left = (at - 45).coerceAtLeast(0)
                    val right = (end + 65).coerceAtMost(block.text.length)
                    val prefix = if (left > 0) "…" else ""
                    val suffix = if (right < block.text.length) "…" else ""
                    add(ReaderMatch(block.item, prefix + block.text.substring(left, right) + suffix,
                        prefix.length + at - left, prefix.length + end - left))
                    from = end
                }
                if (size >= limit) break
            }
        }
    }
}

private val headingLevels = mapOf(E.ATX_1 to 1, E.ATX_2 to 2, E.ATX_3 to 3,
    E.ATX_4 to 4, E.ATX_5 to 5, E.ATX_6 to 6, E.SETEXT_1 to 1, E.SETEXT_2 to 2)

private val inlineLink = Regex("""!?\[([^]]*)]\([^)]*\)|\[([^]]+)]\[[^]]*]""")
private val markup = Regex("""(?m)^ {0,3}(#{1,6}\s+|>\s*|[-+*]\s+|\d+[.)]\s+)|[\x60*_~]+|<[^>]+>""")
private val whitespace = Regex("""\s+""")

/** Build once from the exact parsed document used by the LazyColumn. Block numbers
 * include the reader header. No second parser or rendering pass is needed.
 */
internal fun readerNavigationContent(state: State.Success): ReaderNavigationContent {
    val headings = mutableListOf<ReaderHeading>()
    val blocks = mutableListOf<ReaderTextBlock>()
    fun raw(node: ASTNode) = state.content.substring(node.startOffset, node.endOffset)
    fun clean(text: String) = whitespace.replace(markup.replace(
        inlineLink.replace(text) { it.groupValues[1].ifEmpty { it.groupValues[2] } }, ""), " ").trim()
    fun visit(node: ASTNode, item: Int) {
        if (node.type == E.CODE_FENCE || node.type == E.CODE_BLOCK) return
        val level = headingLevels[node.type]
        if (level != null) {
            val title = clean(raw(node).lineSequence().let { lines ->
                if (node.type == E.SETEXT_1 || node.type == E.SETEXT_2) lines.dropLastLine() else lines.joinToString(" ")
            }).trimEnd('#').trim()
            if (title.isNotBlank()) headings.add(ReaderHeading(item, level, title))
        } else node.children.forEach { visit(it, item) }
    }
    state.node.children.forEachIndexed { index, node ->
        if (node.type == E.LINK_DEFINITION || node.type == HORIZONTAL_RULE) return@forEachIndexed
        val item = index + 1
        val text = clean(if (node.type == E.SETEXT_1 || node.type == E.SETEXT_2) raw(node).lineSequence().dropLastLine() else raw(node))
        if (text.isNotBlank()) blocks.add(ReaderTextBlock(item, text))
        visit(node, item)
    }
    return ReaderNavigationContent(headings, blocks)
}

private fun Sequence<String>.dropLastLine() = toList().dropLastWhile { it.isBlank() }.dropLast(1).joinToString(" ")
