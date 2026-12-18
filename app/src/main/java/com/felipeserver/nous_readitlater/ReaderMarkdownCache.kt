package com.felipeserver.nous_readitlater

import android.content.Context
import java.io.File
import com.felipeserver.nous_readitlater.markdown.State
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Process-local LRU of syntax trees, not views or style-dependent text layout.
 * The complete prepared source is the key (no hash collisions). Never retain failed parses.
 * Bound both entry count and total UTF-16 source units; AST overhead is additional.
 * The epoch invalidates writes from parses which started before a memory-pressure clear.
 */
internal class ReaderMarkdownMemoryCache(
    private val maxEntries: Int = 8,
    private val maxSourceUnits: Int = 750_000,
) {
    private val entries = LinkedHashMap<String, State.Success>(16, 0.75f, true)
    private var sourceUnits = 0
    private var generation = 0L

    init {
        require(maxEntries > 0)
        require(maxSourceUnits > 0)
    }

    @Synchronized
    fun generation(): Long = generation

    @Synchronized
    fun peek(markdown: String): State.Success? = entries[markdown]

    @Synchronized
    fun store(markdown: String, state: State.Success, expectedGeneration: Long): Boolean {
        if (expectedGeneration != generation || markdown.length > maxSourceUnits) return false
        entries.put(markdown, state)?.let { sourceUnits -= markdown.length }
        sourceUnits += markdown.length
        while (entries.size > maxEntries || sourceUnits > maxSourceUnits) {
            val iterator = entries.entries.iterator()
            sourceUnits -= iterator.next().key.length
            iterator.remove()
        }
        return true
    }

    @Synchronized
    fun clear() {
        generation++
        entries.clear()
        sourceUnits = 0
    }
}

internal object ReaderMarkdownCache {
    private val memory = ReaderMarkdownMemoryCache()
    private val parseMutex = Mutex()

    fun peek(markdown: String): State.Success? = memory.peek(markdown)

    suspend fun getOrParse(markdown: String, context: Context? = null): State = withContext(Dispatchers.Default) {
        val generation = memory.generation()
        memory.peek(markdown) ?: parseMutex.withLock {
            memory.peek(markdown)?.let { return@withLock it }
            val disk = context?.let { ReaderAstDiskCache(File(it.applicationContext.cacheDir, "reader-ast-v1-mp0450-jb079")) }
            val restored = withContext(Dispatchers.IO) { disk?.load(markdown) }
            val parsed = restored ?: parseMarkdown(markdown, referenceLinkHandler = ReaderReferenceLinks())
            if (parsed is State.Success) {
                val retained = memory.store(markdown, parsed, generation)
                if (retained && restored == null) withContext(Dispatchers.IO) { disk?.save(markdown, parsed) }
            }
            parsed
        }
    }

    fun clear() = memory.clear()
}
