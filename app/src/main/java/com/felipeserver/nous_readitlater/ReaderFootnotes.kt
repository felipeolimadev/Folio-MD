package com.felipeserver.nous_readitlater

import java.util.Locale

/**
 * Expands the deliberately small, portable Markdown footnote syntax for the reader only.
 *
 * Stored Markdown and Drive payloads are never rewritten. Definitions are moved to the end
 * of the rendered copy and become ordinary headings/links, so the existing renderer and
 * LazyColumn can navigate them without a second rendering engine.
 */
internal object ReaderFootnotes {
    private data class Definition(val lines: List<String>)
    private data class InlineCodeState(var ticks: Int = 0)

    private val definitionPattern = Regex("""^ {0,3}\[\^(.+?)]\s*:\s*(.*)$""")

    fun expand(markdown: String): String {
        if (markdown.isBlank() || markdown.length > 2_000_000) return markdown

        val definitions = linkedMapOf<String, Definition>()
        val body = mutableListOf<String>()
        var fenceCharacter: Char? = null
        var fenceLength = 0
        val lines = markdown.split('\n')
        var index = 0

        while (index < lines.size) {
            val line = lines[index]
            val fence = openingFence(line)
            if (fenceCharacter != null) {
                body += line
                if (closesFence(line, fenceCharacter, fenceLength)) {
                    fenceCharacter = null
                    fenceLength = 0
                }
                index++
                continue
            }
            if (fence != null) {
                fenceCharacter = fence.first
                fenceLength = fence.second
                body += line
                index++
                continue
            }

            val match = definitionPattern.matchEntire(line)
            if (match == null) {
                body += line
                index++
                continue
            }

            val label = normalizeLabel(match.groupValues[1])
            val content = mutableListOf(match.groupValues[2])
            var next = index + 1
            while (next < lines.size) {
                val continuation = lines[next]
                if (continuation.isBlank()) {
                    if (next + 1 < lines.size && isIndented(lines[next + 1])) {
                        content += ""
                        next++
                        continue
                    }
                    break
                }
                if (!isIndented(continuation)) break
                content += if (continuation.startsWith('\t')) continuation.drop(1)
                    else continuation.drop(4)
                next++
            }
            if (label.isNotEmpty() && label !in definitions) {
                definitions[label] = Definition(content.dropLastWhile(String::isBlank))
            }
            index = next
        }

        if (definitions.isEmpty()) return markdown

        val numberByLabel = linkedMapOf<String, Int>()
        val referencesByNumber = linkedMapOf<Int, Int>()
        val inlineCodeState = InlineCodeState()
        fenceCharacter = null
        fenceLength = 0
        val transformed = body.map { line ->
            val fence = openingFence(line)
            if (fenceCharacter != null) {
                inlineCodeState.ticks = 0
                if (closesFence(line, fenceCharacter, fenceLength)) {
                    fenceCharacter = null
                    fenceLength = 0
                }
                line
            } else if (fence != null) {
                inlineCodeState.ticks = 0
                fenceCharacter = fence.first
                fenceLength = fence.second
                line
            } else if (isIndented(line)) {
                inlineCodeState.ticks = 0
                line
            } else {
                replaceReferences(line, definitions, numberByLabel, referencesByNumber, inlineCodeState)
            }
        }

        if (numberByLabel.isEmpty()) return markdown

        val definitionByNumber = numberByLabel.entries.associate { (label, number) ->
            number to definitions.getValue(label)
        }
        return buildString {
            append(transformed.joinToString("\n").trimEnd())
            append("\n\n### Notas de rodapé\n\n")
            numberByLabel.values.sorted().forEach { number ->
                append("#### Nota ").append(number).append("\n\n")
                append(definitionByNumber.getValue(number).lines.joinToString("\n"))
                append("\n\n")
                repeat(referencesByNumber[number] ?: 0) { occurrence ->
                    if (occurrence > 0) append(' ')
                    append("[↩ Voltar](#folio-footnote-ref-")
                        .append(number)
                        .append('-')
                        .append(occurrence + 1)
                        .append(')')
                }
                append("\n\n")
            }
        }
    }

    private fun replaceReferences(
        line: String,
        definitions: Map<String, Definition>,
        numberByLabel: MutableMap<String, Int>,
        referencesByNumber: MutableMap<Int, Int>,
        inlineCodeState: InlineCodeState,
    ): String {
        val result = StringBuilder(line.length + 16)
        var index = 0
        var codeTicks = inlineCodeState.ticks
        while (index < line.length) {
            if (codeTicks == 0 && line[index] == '\\') {
                result.append(line[index])
                if (index + 1 < line.length) result.append(line[index + 1])
                index += 2
                continue
            }
            if (line[index] == '`') {
                var end = index + 1
                while (end < line.length && line[end] == '`') end++
                val run = end - index
                if (codeTicks == 0) codeTicks = run else if (codeTicks == run) codeTicks = 0
                result.append(line, index, end)
                index = end
                continue
            }
            if (codeTicks == 0 && line.startsWith("[^", index)) {
                val close = line.indexOf(']', index + 2)
                if (close > index + 2) {
                    val label = normalizeLabel(line.substring(index + 2, close))
                    val number = if (label in definitions) {
                        numberByLabel.getOrPut(label) { numberByLabel.size + 1 }
                    } else null
                    if (number != null) {
                        referencesByNumber[number] = (referencesByNumber[number] ?: 0) + 1
                        result.append('[').append(number).append("](#nota-").append(number).append(')')
                        index = close + 1
                        continue
                    }
                }
            }
            result.append(line[index])
            index++
        }
        inlineCodeState.ticks = codeTicks
        return result.toString()
    }

    private fun normalizeLabel(value: String): String =
        value.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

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
