package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.markdown.State
import org.intellij.markdown.MarkdownElementTypes as E
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.MarkdownTokenTypes.Companion.HORIZONTAL_RULE
import java.text.Normalizer
import java.util.Locale

internal data class ReaderHeading(val item: Int, val level: Int, val title: String)
internal data class ReaderTextBlock(val item: Int, val text: String)
internal data class ReaderMatch(val item: Int, val text: String, val start: Int, val end: Int)

internal data class ReaderNavigationContent(
    val headings: List<ReaderHeading>,
    val blocks: List<ReaderTextBlock>,
    val anchors: Map<String, Int> = emptyMap(),
) {
    fun itemForAnchor(fragment: String): Int? =
        anchors[fragment] ?: anchors[fragment.lowercase(Locale.ROOT)]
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
// Some publishers encode section titles as standalone styled paragraphs, not h1–h6.
private val numberedSection = Regex("""(?i)^(?:part|chapter|section|parte|capítulo|seção)\s+(\d{1,3})([a-z]?)\s*[:.：–—-]\s+.{1,150}$""")
private val fragmentLink = Regex("""\[([^]\n]+)]\((?:https?://[^\s)#]+)?#[^\s)]+\)""")
private val explicitHeadingAnchor = Regex("""\{#([^\}\s]+)\}""")
private val htmlAnchorAttribute = Regex("""(?i)\b(?:id|name)\s*=\s*(['\"])(.*?)\1""")
private val footnoteReferenceLink = Regex(
    """\[[^]]+]\(https://folio\.invalid/#nota-(\d+)\)""",
    RegexOption.IGNORE_CASE,
)
private val whitespace = Regex("""\s+""")

/** Build once from the exact parsed document used by the LazyColumn. Block numbers
 * include the reader header. No second parser or rendering pass is needed.
 */
internal fun readerNavigationContent(state: State.Success): ReaderNavigationContent {
    val headings = mutableListOf<ReaderHeading>()
    val blocks = mutableListOf<ReaderTextBlock>()
    val paragraphCandidates = mutableListOf<Pair<Int, String>>()
    val tocLabels = mutableSetOf<String>()
    val tocItems = mutableSetOf<Int>()
    val anchorTargets = linkedMapOf<String, Int>()
    val footnoteReferenceCounts = mutableMapOf<Int, Int>()
    fun raw(node: ASTNode) = state.content.substring(node.startOffset, node.endOffset)
    fun clean(text: String) = whitespace.replace(markup.replace(
        inlineLink.replace(text) { it.groupValues[1].ifEmpty { it.groupValues[2] } }, ""), " ").trim()
    fun visit(node: ASTNode, item: Int) {
        if (node.type == E.CODE_FENCE || node.type == E.CODE_BLOCK) return
        val level = headingLevels[node.type]
        if (level != null) {
            val headingSource = raw(node)
            explicitHeadingAnchor.findAll(headingSource).forEach { match ->
                val id = match.groupValues[1]
                anchorTargets[id] = item
                anchorTargets[id.lowercase(Locale.ROOT)] = item
            }
            val title = clean(headingSource.replace(explicitHeadingAnchor, "").lineSequence().let { lines ->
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
        val source = raw(node).trim()
        if (node.type != E.CODE_FENCE && node.type != E.CODE_BLOCK) {
            htmlAnchorAttribute.findAll(source).forEach { match ->
                val id = match.groupValues[2]
                if (id.isNotBlank()) {
                    anchorTargets[id] = item
                    anchorTargets[id.lowercase(Locale.ROOT)] = item
                }
            }
            footnoteReferenceLink.findAll(source).forEach { match ->
                val number = match.groupValues[1].toIntOrNull() ?: return@forEach
                val occurrence = (footnoteReferenceCounts[number] ?: 0) + 1
                footnoteReferenceCounts[number] = occurrence
                anchorTargets["folio-footnote-ref-$number-$occurrence"] = item
            }
        }
        if (node.type != E.CODE_FENCE && node.type != E.CODE_BLOCK && !source.startsWith("![")) {
            val links = fragmentLink.findAll(source).toList()
            if (links.isNotEmpty()) {
                tocItems.add(item)
                links.forEach { tocLabels.add(clean(it.groupValues[1]).lowercase()) }
            }
            if (node.type == E.PARAGRAPH && text.length in 3..170 && !text.contains('\n') &&
                source.lineSequence().count { it.isNotBlank() } == 1) {
                paragraphCandidates.add(item to text)
            }
        }
        visit(node, item)
    }
    // Only add independently identifiable section labels, not arbitrary bold sentences.
    // Prefer body occurrences over the linked TOC. Some converters strip links entirely;
    // for repeated numbered labels, the later standalone paragraph is the body section.
    val explicit = headings.map { it.title.lowercase() }.toSet()
    val fallback = paragraphCandidates.filter { (item, title) ->
        item !in tocItems && title.lowercase() !in explicit &&
            (numberedSection.matches(title) || title.lowercase() in tocLabels)
    }.groupBy { it.second.lowercase() }.values.map { candidates ->
        val (item, title) = candidates.last()
        val suffix = numberedSection.matchEntire(title)?.groupValues?.get(2).orEmpty()
        ReaderHeading(item, if (suffix.isNotEmpty()) 2 else 1, title)
    }
    val slugOccurrences = mutableMapOf<String, Int>()
    headings.sortedBy { it.item }.forEach { heading ->
        val base = headingSlug(heading.title)
        if (base.isNotEmpty()) {
            val occurrence = (slugOccurrences[base] ?: 0) + 1
            slugOccurrences[base] = occurrence
            val slug = if (occurrence == 1) base else base + "-" + (occurrence - 1)
            anchorTargets[slug] = heading.item
        }
    }
    return ReaderNavigationContent(
        (headings + fallback).distinctBy { it.item to it.title }.sortedBy { it.item },
        blocks,
        anchorTargets,
    )
}

private fun headingSlug(title: String): String {
    val decomposed = Normalizer.normalize(title, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
    return decomposed.lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}\\s-]"), "")
        .trim()
        .replace(Regex("\\s+"), "-")
        .replace(Regex("-+"), "-")
}

private fun Sequence<String>.dropLastLine() = toList().dropLastWhile { it.isBlank() }.dropLast(1).joinToString(" ")
