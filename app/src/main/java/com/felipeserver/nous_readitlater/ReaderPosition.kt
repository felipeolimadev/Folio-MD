package com.felipeserver.nous_readitlater

import android.content.Context
import kotlin.math.roundToInt

internal data class ReaderPosition(val offset: Int, val range: Int, val layout: String) {
    fun target(newRange: Int, newLayout: String): Int =
        if (layout == newLayout) offset.coerceIn(0, newRange)
        else if (range > 0) (offset.toDouble() / range * newRange).roundToInt().coerceIn(0, newRange)
        else 0
}

internal class ReaderPositionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("folio_reader_positions", Context.MODE_PRIVATE)
    fun activeArticle(): String? = prefs.getString("active", null)
    fun setActiveArticle(id: String?) {
        if (activeArticle() != id) prefs.edit().putString("active", id).apply()
    }
    fun load(id: String): ReaderPosition? {
        val offset = prefs.getInt("$id.offset", -1)
        if (offset < 0) return null
        return ReaderPosition(offset, prefs.getInt("$id.range", 0), prefs.getString("$id.layout", "").orEmpty())
    }
    fun save(id: String, position: ReaderPosition) {
        if (load(id) == position) return
        prefs.edit().putInt("$id.offset", position.offset).putInt("$id.range", position.range)
            .putString("$id.layout", position.layout).apply()
    }
}

internal fun maximumReadProgress(previous: Float, current: Float): Float =
    maxOf(previous.takeIf(Float::isFinite) ?: 0f, current.takeIf(Float::isFinite) ?: 0f).coerceIn(0f, 1f)

/** Keep literal SVG in fenced/inline code; remove decorative markup from prose.
 * Meaningful SVG titles/descriptions remain as readable text, never executable markup.
 */
internal fun stripInlineSvg(markdown: String): String {
    val protected = Regex("""(?ms)^ {0,3}(`{3,}|~{3,})[^\n]*\n.*?^ {0,3}\1[ \t]*$|(`+)[^\n]*?\2""")
    val svg = Regex("""(?is)<svg\b[^>]*>.*?</svg\s*>|<svg\b[^>]*?/\s*>""")
    val title = Regex("""(?is)<(?:title|desc)\b[^>]*>(.*?)</(?:title|desc)\s*>""")
    fun clean(part: String) = svg.replace(part) { match ->
        val labels = title.findAll(match.value).map { it.groupValues[1].replace(Regex("<[^>]*>"), "").trim() }
            .filter { it.isNotBlank() && !it.lowercase().matches(Regex(".*(?:quotation mark|quote icon|aspas|ícone).*")) }
            .distinct().toList()
        if (match.value.contains(Regex("""(?i)aria-hidden\s*=\s*["']true["']"""))) "" else labels.joinToString(" — ")
    }
    return buildString {
        var start = 0
        protected.findAll(markdown).forEach { match ->
            append(clean(markdown.substring(start, match.range.first)))
            append(match.value)
            start = match.range.last + 1
        }
        append(clean(markdown.substring(start)))
    }
}
