package com.felipeserver.nous_readitlater

/**
 * The Markdown renderer handles absolute URL annotations consistently, while fragment-only
 * destinations are not reliably dispatched through LocalUriHandler. Promote only internal
 * fragment destinations in the reader's transient render copy; persisted Markdown is untouched.
 */
internal object ReaderInternalLinks {
    const val INTERNAL_HOST = "folio.invalid"
    private const val INTERNAL_BASE = "https://$INTERNAL_HOST/"

    private data class InlineCodeState(var ticks: Int = 0)

    private val markdownLinkDestination = Regex("""(\]\(\s*)(<)?(#[^\s)>]+)(>)?""")
    private val referenceLinkDefinition = Regex("""(^ {0,3}\[(.+?)]\s*:\s*)(<)?(#[^\s>]+)(>?)""")
    private val htmlHref = Regex("""(?i)(href\s*=\s*['\"])#([^'\"]+)(['\"])""")

    fun promoteFragmentLinks(markdown: String): String {
        if (markdown.isBlank() || markdown.length > 2_000_000) return markdown
        val lines = markdown.split('\n')
        val result = ArrayList<String>(lines.size)
        val inlineCode = InlineCodeState()
        var fenceCharacter: Char? = null
        var fenceLength = 0

        lines.forEach { line ->
            val fence = openingFence(line)
            if (fenceCharacter != null) {
                inlineCode.ticks = 0
                result += line
                if (closesFence(line, fenceCharacter, fenceLength)) {
                    fenceCharacter = null
                    fenceLength = 0
                }
            } else if (fence != null) {
                inlineCode.ticks = 0
                fenceCharacter = fence.first
                fenceLength = fence.second
                result += line
            } else if (isIndented(line)) {
                inlineCode.ticks = 0
                result += line
            } else {
                result += transformOutsideInlineCode(line, inlineCode)
            }
        }
        return result.joinToString("\n")
    }

    private fun transformOutsideInlineCode(line: String, state: InlineCodeState): String {
        val result = StringBuilder(line.length + 32)
        var index = 0
        var segmentStart = 0

        while (index < line.length) {
            if (state.ticks == 0 && line[index] == '\\') {
                index = (index + 2).coerceAtMost(line.length)
                continue
            }
            if (line[index] != '`') {
                index++
                continue
            }

            var end = index + 1
            while (end < line.length && line[end] == '`') end++
            val run = end - index
            if (state.ticks == 0) {
                result.append(transformPlainMarkdown(line.substring(segmentStart, index)))
                result.append(line, index, end)
                state.ticks = run
                segmentStart = end
            } else if (state.ticks == run) {
                result.append(line, segmentStart, end)
                state.ticks = 0
                segmentStart = end
            }
            index = end
        }

        val tail = line.substring(segmentStart)
        result.append(if (state.ticks == 0) transformPlainMarkdown(tail) else tail)
        return result.toString()
    }

    private fun transformPlainMarkdown(source: String): String {
        var transformed = markdownLinkDestination.replace(source) { match ->
            match.groupValues[1] + (match.groupValues[2].takeIf(String::isNotEmpty) ?: "") +
                INTERNAL_BASE + match.groupValues[3] +
                (match.groupValues[4].takeIf(String::isNotEmpty) ?: "")
        }
        transformed = referenceLinkDefinition.replace(transformed) { match ->
            // Group 1 already contains the complete `[label]: ` prefix (including group 2).
            // Appending group 2 again corrupts the definition and prevents reference resolution.
            match.groupValues[1] + (match.groupValues[3].takeIf(String::isNotEmpty) ?: "") +
                INTERNAL_BASE + match.groupValues[4] +
                (match.groupValues[5].takeIf(String::isNotEmpty) ?: "")
        }
        return htmlHref.replace(transformed) { match ->
            match.groupValues[1] + INTERNAL_BASE + "#" + match.groupValues[2] + match.groupValues[3]
        }
    }

    private fun isIndented(line: String): Boolean =
        line.startsWith('\t') || line.startsWith("    ")

    private fun openingFence(line: String): Pair<Char, Int>? {
        val indent = line.takeWhile { it == ' ' }.length
        if (indent > 3) return null
        val content = line.drop(indent)
        val marker = content.firstOrNull()?.takeIf { it == '`' || it == '~' } ?: return null
        val length = content.takeWhile { it == marker }.length
        return (marker to length).takeIf { length >= 3 }
    }

    private fun closesFence(line: String, marker: Char, minimumLength: Int): Boolean {
        val indent = line.takeWhile { it == ' ' }.length
        if (indent > 3) return false
        val content = line.drop(indent)
        val length = content.takeWhile { it == marker }.length
        return length >= minimumLength && content.drop(length).isBlank()
    }
}
