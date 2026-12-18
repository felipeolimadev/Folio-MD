package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.markdown.ReferenceLinkHandler
import com.felipeserver.nous_readitlater.markdown.State
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.CompositeASTNode
import org.intellij.markdown.ast.LeafASTNode
import org.intellij.markdown.ast.impl.ListCompositeNode
import org.intellij.markdown.ast.impl.ListItemCompositeNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.BasicFileAttributes
import java.security.MessageDigest
import java.util.PriorityQueue

/** The renderer can register additional links during rendering. Capture the parse-time
 * dictionary separately and synchronize access when a cached tree is shared.
 */
internal class ReaderReferenceLinks : ReferenceLinkHandler {
    private val links = LinkedHashMap<String, String?>()
    @Synchronized override fun store(label: String, destination: String?) {
        links[label.lowercase()] = destination
    }
    @Synchronized override fun find(label: String): String = links[label.lowercase()].orEmpty()
    @Synchronized fun snapshot(): Map<String, String?> = links.toMap()
}

/** Private disposable cache. No Java object deserialization, Views or device paths in sync.
 * The schema and type table are tied to Material Markdown renderer / JetBrains Markdown 0.7.9.
 * A missing/invalid/unsupported entry falls back to parsing the canonical Markdown.
 */
internal class ReaderAstDiskCache(private val directory: File) {
    private companion object {
        const val MAGIC = "FOLIO-AST-1-MP0450-JB079"
        const val MAX_ENTRY = 4 * 1024 * 1024
        const val MAX_TOTAL = 32L * 1024 * 1024
        const val MAX_ENTRIES = 128
        const val MAX_NODES = 150_000
        const val MAX_DEPTH = 96
        const val MAX_SOURCE = 750_000
        const val MAX_LINKS = 20_000
        // Stable, explicit identities; tokens and composite types can share the same name.
        val types = listOf(
            MarkdownElementTypes.MARKDOWN_FILE,
            MarkdownElementTypes.UNORDERED_LIST,
            MarkdownElementTypes.ORDERED_LIST,
            MarkdownElementTypes.LIST_ITEM,
            MarkdownElementTypes.BLOCK_QUOTE,
            MarkdownElementTypes.CODE_FENCE,
            MarkdownElementTypes.CODE_BLOCK,
            MarkdownElementTypes.CODE_SPAN,
            MarkdownElementTypes.HTML_BLOCK,
            MarkdownElementTypes.PARAGRAPH,
            MarkdownElementTypes.EMPH,
            MarkdownElementTypes.STRONG,
            MarkdownElementTypes.LINK_DEFINITION,
            MarkdownElementTypes.LINK_LABEL,
            MarkdownElementTypes.LINK_DESTINATION,
            MarkdownElementTypes.LINK_TITLE,
            MarkdownElementTypes.LINK_TEXT,
            MarkdownElementTypes.INLINE_LINK,
            MarkdownElementTypes.FULL_REFERENCE_LINK,
            MarkdownElementTypes.SHORT_REFERENCE_LINK,
            MarkdownElementTypes.IMAGE,
            MarkdownElementTypes.AUTOLINK,
            MarkdownElementTypes.SETEXT_1,
            MarkdownElementTypes.SETEXT_2,
            MarkdownElementTypes.ATX_1,
            MarkdownElementTypes.ATX_2,
            MarkdownElementTypes.ATX_3,
            MarkdownElementTypes.ATX_4,
            MarkdownElementTypes.ATX_5,
            MarkdownElementTypes.ATX_6,
            MarkdownTokenTypes.TEXT,
            MarkdownTokenTypes.CODE_LINE,
            MarkdownTokenTypes.BLOCK_QUOTE,
            MarkdownTokenTypes.HTML_BLOCK_CONTENT,
            MarkdownTokenTypes.SINGLE_QUOTE,
            MarkdownTokenTypes.DOUBLE_QUOTE,
            MarkdownTokenTypes.LPAREN,
            MarkdownTokenTypes.RPAREN,
            MarkdownTokenTypes.LBRACKET,
            MarkdownTokenTypes.RBRACKET,
            MarkdownTokenTypes.LT,
            MarkdownTokenTypes.GT,
            MarkdownTokenTypes.COLON,
            MarkdownTokenTypes.EXCLAMATION_MARK,
            MarkdownTokenTypes.HARD_LINE_BREAK,
            MarkdownTokenTypes.EOL,
            MarkdownTokenTypes.LINK_ID,
            MarkdownTokenTypes.ATX_HEADER,
            MarkdownTokenTypes.ATX_CONTENT,
            MarkdownTokenTypes.SETEXT_1,
            MarkdownTokenTypes.SETEXT_2,
            MarkdownTokenTypes.SETEXT_CONTENT,
            MarkdownTokenTypes.EMPH,
            MarkdownTokenTypes.BACKTICK,
            MarkdownTokenTypes.ESCAPED_BACKTICKS,
            MarkdownTokenTypes.LIST_BULLET,
            MarkdownTokenTypes.URL,
            MarkdownTokenTypes.HORIZONTAL_RULE,
            MarkdownTokenTypes.LIST_NUMBER,
            MarkdownTokenTypes.FENCE_LANG,
            MarkdownTokenTypes.CODE_FENCE_START,
            MarkdownTokenTypes.CODE_FENCE_CONTENT,
            MarkdownTokenTypes.CODE_FENCE_END,
            MarkdownTokenTypes.LINK_TITLE,
            MarkdownTokenTypes.AUTOLINK,
            MarkdownTokenTypes.EMAIL_AUTOLINK,
            MarkdownTokenTypes.HTML_TAG,
            MarkdownTokenTypes.BAD_CHARACTER,
            MarkdownTokenTypes.WHITE_SPACE,
            GFMTokenTypes.TILDE,
            GFMTokenTypes.TABLE_SEPARATOR,
            GFMTokenTypes.GFM_AUTOLINK,
            GFMTokenTypes.CHECK_BOX,
            GFMTokenTypes.CELL,
            GFMTokenTypes.DOLLAR,
            GFMTokenTypes.ALERT_TITLE,
            GFMElementTypes.STRIKETHROUGH,
            GFMElementTypes.TABLE,
            GFMElementTypes.HEADER,
            GFMElementTypes.ROW,
            GFMElementTypes.INLINE_MATH,
            GFMElementTypes.BLOCK_MATH,
            GFMElementTypes.ALERT,
        )
        val typeIds = types.withIndex().associate { it.value to it.index }
    }

    private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
    private fun sourceDigest(source: String) = digest(source.toByteArray(Charsets.UTF_8))
    private fun file(source: String): File = File(directory, sourceDigest(source).joinToString("") { "%02x".format(it) } + ".ast")

    fun load(source: String): State.Success? {
        if (source.length > MAX_SOURCE) return null
        val file = file(source)
        if (!file.isFile) return null
        return try {
            require(file.length() in 33L..MAX_ENTRY.toLong())
            val bytes = file.readBytes()
            require(bytes.size in 33..MAX_ENTRY)
            val payload = bytes.copyOfRange(32, bytes.size)
            require(digest(payload).contentEquals(bytes.copyOfRange(0, 32)))
            val input = DataInputStream(ByteArrayInputStream(payload))
            require(input.readUTF() == MAGIC)
            val storedDigest = ByteArray(32).also { input.readFully(it) }
            require(storedDigest.contentEquals(sourceDigest(source)))
            require(input.readInt() == source.length)
            var count = 0
            fun readNode(depth: Int): ASTNode {
                require(depth <= MAX_DEPTH && ++count <= MAX_NODES)
                val type = types[input.readUnsignedByte()]
                val start = input.readInt()
                val end = input.readInt()
                val composite = input.readBoolean()
                val size = input.readInt()
                require(start in 0..source.length && end in start..source.length)
                require(size in 0..(MAX_NODES-count) && size <= input.available()/14)
                require(composite || size == 0)
                val children = List(size) { readNode(depth+1) }
                require(children.all { it.startOffset >= start && it.endOffset <= end })
                val node = when {
                    !composite -> LeafASTNode(type, start, end)
                    type == MarkdownElementTypes.UNORDERED_LIST || type == MarkdownElementTypes.ORDERED_LIST -> ListCompositeNode(type, children)
                    type == MarkdownElementTypes.LIST_ITEM -> ListItemCompositeNode(children)
                    else -> CompositeASTNode(type, children)
                }
                require(node.startOffset == start && node.endOffset == end)
                return node
            }
            val root = readNode(0)
            require(root.type == MarkdownElementTypes.MARKDOWN_FILE)
            val links = ReaderReferenceLinks()
            val linkCount = input.readInt()
            require(linkCount in 0..MAX_LINKS)
            repeat(linkCount) {
                val label = readString(input)
                val destination = if (input.readBoolean()) readString(input) else null
                links.store(label, destination)
            }
            require(input.available() == 0)
            file.setLastModified(System.currentTimeMillis())
            State.Success(root, source, true, links)
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    fun save(source: String, state: State.Success) {
        if (source.length > MAX_SOURCE || state.content != source || !state.linksLookedUp) return
        val links = (state.referenceLinkHandler as? ReaderReferenceLinks)?.snapshot() ?: return
        if (links.size > MAX_LINKS) return
        var temporary: File? = null
        try {
            val payload = ByteArrayOutputStream()
            val output = DataOutputStream(payload)
            output.writeUTF(MAGIC)
            output.write(sourceDigest(source))
            output.writeInt(source.length)
            var count = 0
            fun writeNode(node: ASTNode, depth: Int) {
                require(depth <= MAX_DEPTH && ++count <= MAX_NODES && payload.size() < MAX_ENTRY - 32)
                val type = typeIds[node.type] ?: error("Unsupported node")
                output.writeByte(type)
                output.writeInt(node.startOffset)
                output.writeInt(node.endOffset)
                output.writeBoolean(node is CompositeASTNode)
                output.writeInt(node.children.size)
                node.children.forEach { writeNode(it, depth+1) }
            }
            writeNode(state.node, 0)
            output.writeInt(links.size)
            links.forEach { (label, destination) ->
                writeString(output, label)
                output.writeBoolean(destination != null)
                if (destination != null) writeString(output, destination)
                require(payload.size() < MAX_ENTRY - 32)
            }
            output.flush()
            val bytes = payload.toByteArray()
            require(bytes.size + 32 <= MAX_ENTRY)
            directory.mkdirs()
            val target = file(source)
            temporary = File.createTempFile("write-", ".tmp", directory)
            temporary.outputStream().use { stream ->
                stream.write(digest(bytes))
                stream.write(bytes)
            }
            Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            prune()
        } catch (_: Exception) {
            // Caching is an optimization, never a condition for reading an article.
        } finally {
            temporary?.delete()
        }
    }

    private fun readString(input: DataInputStream): String {
        val size = input.readInt()
        require(size in 0..minOf(MAX_ENTRY, input.available()))
        return ByteArray(size).also { input.readFully(it) }.toString(Charsets.UTF_8)
    }

    private fun writeString(output: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_ENTRY)
        output.writeInt(bytes.size)
        output.write(bytes)
    }

    private data class CacheFile(
        val path: java.nio.file.Path,
        val modifiedAt: Long,
        val size: Long,
    )

    private val oldestFirst = compareBy<CacheFile> { it.modifiedAt }
        .thenBy { it.path.fileName.toString() }

    /** Keep the newest bounded set without materializing/sorting the whole cache directory. */
    private fun prune() {
        val newest = PriorityQueue<CacheFile>(MAX_ENTRIES + 1, oldestFirst)
        Files.newDirectoryStream(directory.toPath(), "*.ast").use { paths ->
            for (path in paths) {
                val attributes = try {
                    Files.readAttributes(path, BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
                } catch (_: Exception) {
                    continue
                }
                if (!attributes.isRegularFile) continue
                val candidate = CacheFile(path, attributes.lastModifiedTime().toMillis(), attributes.size())
                if (newest.size < MAX_ENTRIES) {
                    newest.add(candidate)
                } else if (oldestFirst.compare(candidate, newest.peek()) > 0) {
                    Files.deleteIfExists(newest.remove().path)
                    newest.add(candidate)
                } else {
                    Files.deleteIfExists(candidate.path)
                }
            }
        }

        var used = 0L
        newest.sortedWith(oldestFirst.reversed()).forEach { entry ->
            if (entry.size > MAX_TOTAL - used) Files.deleteIfExists(entry.path)
            else used += entry.size
        }
    }
}
