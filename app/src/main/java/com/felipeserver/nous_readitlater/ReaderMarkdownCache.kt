package com.felipeserver.nous_readitlater

import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Process-local cache of syntax trees, not views or style-dependent text layout.
 * The complete prepared source is the key (no hash collisions). Never retain failed parses.
 * Bound both entry count and total UTF-16 source units; AST overhead is additional.
 */
internal object ReaderMarkdownCache {
    private const val MAX_ENTRIES = 8
    private const val MAX_SOURCE_UNITS = 750_000
    private val entries = LinkedHashMap<String, State.Success>(16, 0.75f, true)
    private val parseMutex = Mutex()
    private var sourceUnits = 0

    @Synchronized
    fun peek(markdown: String): State.Success? = entries[markdown]

    suspend fun getOrParse(markdown: String): State = withContext(Dispatchers.Default) {
        peek(markdown) ?: parseMutex.withLock {
            peek(markdown) ?: parseMarkdown(markdown).also { if (it is State.Success) store(markdown, it) }
        }
    }

    @Synchronized
    private fun store(markdown: String, state: State.Success) {
        if (markdown.length > MAX_SOURCE_UNITS) return
        entries.put(markdown, state)?.let { sourceUnits -= markdown.length }
        sourceUnits += markdown.length
        while (entries.size > MAX_ENTRIES || sourceUnits > MAX_SOURCE_UNITS) {
            val iterator = entries.entries.iterator()
            sourceUnits -= iterator.next().key.length
            iterator.remove()
        }
    }

    @Synchronized
    fun clear() {
        entries.clear()
        sourceUnits = 0
    }
}
