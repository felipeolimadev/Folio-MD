package com.felipeserver.nous_readitlater.sync

import android.graphics.BitmapFactory
import android.text.Html
import com.felipeserver.nous_readitlater.network.PublicNetworkAddressPolicy
import com.felipeserver.nous_readitlater.network.PublicNetworkDns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.MarkdownParser
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.Proxy
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Extract Markdown and bounded HTML image references without treating code as media. */
internal object MarkdownMediaReferences {
    data class Reference(
        val reference: String,
        val start: Int,
        val end: Int,
        val altText: String? = null,
        val titleSuffix: String? = null,
        /** Prefix used when a lazy data-src attribute must become an active src attribute. */
        val replacementPrefix: String = "",
        /** All-or-nothing rewrite plan for one lazy srcset attribute. */
        val srcsetReplacement: SrcsetReplacement? = null,
    )

    data class SrcsetReplacement(
        val sourceValue: String,
        val sourceValueStart: Int,
        val targetStart: Int,
        val targetEnd: Int,
        val targetPrefix: String,
    )

    private data class Definition(val destination: String, val titleSuffix: String?)
    private data class HtmlAttribute(
        val name: String,
        val nameStart: Int,
        val nameEnd: Int,
        val valueStart: Int,
        val valueEnd: Int,
        val value: String,
    )

    private val inlineImage = Regex("""!\[([^]]*)]\((<[^>]+>|(?:\\.|[^)\s])+)(?:\s+(?:"[^"]*"|'[^']*'|\([^)]*\)))?\)""")
    private val referenceImage = Regex("""!\[([^]]*)](?:\s*\[([^]]*)])?""")
    private val referenceDefinition = Regex(
        """^ {0,3}\[([^]]+)]\s*:\s*(<[^>]+>|(?:\\.|[^\s])+)(\s+(?:"[^"]*"|'[^']*'|\([^)]*\)))?\s*$""",
    )
    private val referenceDefinitionLabel = Regex("""^ {0,3}\[([^]]+)]\s*:\s*$""")
    private val referenceDestination = Regex(
        """^ {0,3}(<[^>]+>|(?:\\.|[^\s])+)(\s+(?:"[^"]*"|'[^']*'|\([^)]*\)))?\s*$""",
    )
    private val referenceTitle = Regex("""(?:"[^"]*"|'[^']*'|\([^)]*\))""")
    private val referenceQuotedTitle = Regex("""(?:"[^"]*"|'[^']*')""")
    private val srcsetDescriptor = Regex("""(?:\d+w|\d+(?:\.\d+)?x)""")
    private val ignoredHtmlTags = setOf("script", "style", "pre", "code")

    fun inline(markdown: String): List<Reference> {
        if (markdown.length > OfflineImagePolicy.MAX_SOURCE) return emptyList()
        val definitions = referenceDefinitions(markdown)
        val root = MarkdownParser(GFMFlavourDescriptor()).buildMarkdownTreeFromString(markdown)
        val stack = ArrayDeque<ASTNode>()
        val htmlNodes = mutableListOf<ASTNode>()
        val refs = mutableListOf<Reference>()
        stack.add(root)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            if (node.type == MarkdownElementTypes.IMAGE) {
                val source = markdown.substring(node.startOffset, node.endOffset)
                val inline = inlineImage.matchEntire(source)
                if (inline != null) {
                    val destination = inline.groups[2] ?: continue
                    val value = destination.value.removePrefix("<").removeSuffix(">")
                    if (value.isNotBlank()) refs += Reference(
                        value,
                        node.startOffset + destination.range.first,
                        node.startOffset + destination.range.last + 1,
                    )
                } else {
                    val referenceMatch = referenceImage.matchEntire(source) ?: continue
                    val altText = referenceMatch.groupValues[1]
                    val rawLabel = referenceMatch.groups[2]?.value?.takeIf { it.isNotEmpty() } ?: altText
                    val definition = definitions[normalizeLabel(rawLabel)] ?: continue
                    if (definition.destination.isNotBlank()) refs += Reference(
                        definition.destination,
                        node.startOffset,
                        node.endOffset,
                        altText,
                        definition.titleSuffix,
                    )
                }
            } else if (node.type.toString().contains("HTML", ignoreCase = true)) {
                // Process HTML nodes in source order below. The scanner consumes each complete
                // node and shares context between nodes because Markdown may split one <picture>
                // element across several AST nodes.
                htmlNodes += node
            } else {
                node.children.asReversed().forEach(stack::addLast)
            }
        }
        val htmlState = HtmlScanState()
        htmlNodes.sortedBy { it.startOffset }.forEach { node ->
            refs += htmlReferences(
                markdown.substring(node.startOffset, node.endOffset), node.startOffset, htmlState,
            )
        }
        return refs.distinctBy { Triple(it.start, it.end, it.reference) }.sortedBy { it.start }
    }

    private data class HtmlScanState(var pictureDepth: Int = 0)

    private fun htmlReferences(source: String, sourceOffset: Int, state: HtmlScanState): List<Reference> {
        val references = mutableListOf<Reference>()
        var cursor = 0
        while (cursor < source.length) {
            val open = source.indexOf('<', cursor)
            if (open < 0) break
            if (source.startsWith("<!--", open)) {
                val commentEnd = source.indexOf("-->", open + 4)
                cursor = if (commentEnd < 0) source.length else commentEnd + 3
                continue
            }
            var nameStart = open + 1
            if (nameStart >= source.length) break
            if (source[nameStart] == '/') {
                val closingEnd = findHtmlTagEnd(source, open)
                if (closingEnd < 0) break
                var closingNameStart = nameStart + 1
                while (closingNameStart < closingEnd && source[closingNameStart].isWhitespace()) closingNameStart++
                var closingNameEnd = closingNameStart
                while (closingNameEnd < closingEnd &&
                    (source[closingNameEnd].isLetterOrDigit() || source[closingNameEnd] == '-' || source[closingNameEnd] == ':')
                ) closingNameEnd++
                if (source.substring(closingNameStart, closingNameEnd).equals("picture", ignoreCase = true) &&
                    state.pictureDepth > 0
                ) state.pictureDepth--
                cursor = closingEnd + 1
                continue
            }
            if (source[nameStart] == '!' || source[nameStart] == '?') {
                val declarationEnd = findHtmlTagEnd(source, open)
                cursor = if (declarationEnd < 0) source.length else declarationEnd + 1
                continue
            }
            if (!source[nameStart].isLetter()) {
                cursor = open + 1
                continue
            }
            val tagNameStart = nameStart
            while (nameStart < source.length &&
                (source[nameStart].isLetterOrDigit() || source[nameStart] == '-' || source[nameStart] == ':')
            ) nameStart++
            val tagEnd = findHtmlTagEnd(source, open)
            if (tagEnd < 0) break
            val tagName = source.substring(tagNameStart, nameStart).lowercase(Locale.ROOT)
            if (tagName == "picture") {
                if (!source.substring(open, tagEnd + 1).trimEnd().endsWith("/>")) state.pictureDepth++
                cursor = tagEnd + 1
                continue
            }
            if (tagName in ignoredHtmlTags) {
                val selfClosing = source.substring(open, tagEnd + 1).trimEnd().endsWith("/>")
                if (selfClosing) {
                    cursor = tagEnd + 1
                } else {
                    val closingTag = Regex("(?is)</\\s*${Regex.escape(tagName)}\\s*>")
                        .find(source, tagEnd + 1)
                    cursor = closingTag?.range?.last?.plus(1) ?: source.length
                }
                continue
            }
            if (tagName == "video") {
                references += htmlAttributeReferences(source, tagName, nameStart, tagEnd, sourceOffset)
                val selfClosing = source.substring(open, tagEnd + 1).trimEnd().endsWith("/>")
                if (selfClosing) {
                    cursor = tagEnd + 1
                } else {
                    val closingTag = Regex("(?is)</\\s*video\\s*>").find(source, tagEnd + 1)
                    cursor = closingTag?.range?.last?.plus(1) ?: source.length
                }
                continue
            }
            if (tagName == "img" || (tagName == "source" && state.pictureDepth > 0)) {
                references += htmlAttributeReferences(source, tagName, nameStart, tagEnd, sourceOffset)
            }
            cursor = tagEnd + 1
        }
        return references
    }

    private fun findHtmlTagEnd(source: String, start: Int): Int {
        var quote: Char? = null
        for (index in start + 1 until source.length) {
            val character = source[index]
            if (quote != null) {
                if (character == quote) quote = null
            } else if (character == '"' || character == '\'') {
                quote = character
            } else if (character == '>') {
                return index
            }
        }
        return -1
    }

    private fun htmlAttributeReferences(
        source: String,
        tagName: String,
        nameEnd: Int,
        tagEnd: Int,
        sourceOffset: Int,
    ): List<Reference> {
        val attributes = mutableListOf<HtmlAttribute>()
        var cursor = nameEnd
        while (cursor < tagEnd) {
            while (cursor < tagEnd && source[cursor].isWhitespace()) cursor++
            if (cursor >= tagEnd || source[cursor] == '/') break
            val nameStart = cursor
            while (cursor < tagEnd && !source[cursor].isWhitespace() &&
                source[cursor] != '=' && source[cursor] != '/' && source[cursor] != '>'
            ) cursor++
            if (cursor == nameStart) {
                cursor++
                continue
            }
            val attributeNameEnd = cursor
            val attributeName = source.substring(nameStart, attributeNameEnd).lowercase(Locale.ROOT)
            while (cursor < tagEnd && source[cursor].isWhitespace()) cursor++
            if (cursor >= tagEnd || source[cursor] != '=') continue
            cursor++
            while (cursor < tagEnd && source[cursor].isWhitespace()) cursor++
            if (cursor >= tagEnd) break

            val valueStart: Int
            val valueEnd: Int
            if (source[cursor] == '"' || source[cursor] == '\'') {
                val quote = source[cursor++]
                valueStart = cursor
                while (cursor < tagEnd && source[cursor] != quote) cursor++
                if (cursor >= tagEnd) break
                valueEnd = cursor
                cursor++
            } else {
                valueStart = cursor
                while (cursor < tagEnd && !source[cursor].isWhitespace() && source[cursor] != '>') cursor++
                valueEnd = cursor
            }
            attributes += HtmlAttribute(
                attributeName, nameStart, attributeNameEnd, valueStart, valueEnd,
                source.substring(valueStart, valueEnd),
            )
        }

        val references = mutableListOf<Reference>()
        when (tagName) {
            "img" -> {
                val lazySource = attributes.firstOrNull { it.name == "data-src" && it.value.isNotBlank() }
                if (lazySource != null) {
                    val activeSource = attributes.firstOrNull { it.name == "src" }
                    if (activeSource != null) {
                        // Keep the lazy URL as the stable key, but replace the placeholder src for
                        // offline rendering so the image is visible without running page scripts.
                        references += Reference(
                            lazySource.value,
                            sourceOffset + activeSource.valueStart,
                            sourceOffset + activeSource.valueEnd,
                        )
                    } else {
                        // Promote data-src to src only when a local copy exists; otherwise the
                        // original lazy-loading markup remains untouched.
                        references += Reference(
                            lazySource.value,
                            sourceOffset + lazySource.nameStart,
                            sourceOffset + lazySource.valueEnd,
                            replacementPrefix = "src" + source.substring(lazySource.nameEnd, lazySource.valueStart),
                        )
                    }
                } else {
                    attributes.firstOrNull { it.name == "src" && it.value.isNotBlank() }?.let { attribute ->
                        references += Reference(
                            attribute.value,
                            sourceOffset + attribute.valueStart,
                            sourceOffset + attribute.valueEnd,
                        )
                    }
                }
                references += lazySrcsetReferences(attributes, source, sourceOffset)
            }
            "source" -> references += lazySrcsetReferences(attributes, source, sourceOffset)
            "video" -> attributes.firstOrNull { it.name == "poster" && it.value.isNotBlank() }?.let { attribute ->
                references += Reference(
                    attribute.value,
                    sourceOffset + attribute.valueStart,
                    sourceOffset + attribute.valueEnd,
                )
            }
        }
        return references
    }

    private fun lazySrcsetReferences(
        attributes: List<HtmlAttribute>,
        source: String,
        sourceOffset: Int,
    ): List<Reference> {
        val lazy = attributes.firstOrNull { it.name == "data-srcset" && it.value.isNotBlank() }
            ?: return attributes.filter { it.name == "srcset" }
                .flatMap { srcsetReferences(it.value, sourceOffset + it.valueStart) }
        val active = attributes.firstOrNull { it.name == "srcset" }
        val replacement = if (active != null) {
            SrcsetReplacement(
                sourceValue = lazy.value,
                sourceValueStart = sourceOffset + lazy.valueStart,
                targetStart = sourceOffset + active.valueStart,
                targetEnd = sourceOffset + active.valueEnd,
                targetPrefix = "",
            )
        } else {
            SrcsetReplacement(
                sourceValue = lazy.value,
                sourceValueStart = sourceOffset + lazy.valueStart,
                targetStart = sourceOffset + lazy.nameStart,
                targetEnd = sourceOffset + lazy.valueEnd,
                targetPrefix = "srcset" + source.substring(lazy.nameEnd, lazy.valueStart),
            )
        }
        return srcsetReferences(lazy.value, replacement.sourceValueStart, replacement)
    }

    private fun srcsetReferences(
        value: String,
        valueOffset: Int,
        replacement: SrcsetReplacement? = null,
    ): List<Reference> {
        val candidates = value.split(',')
        val references = mutableListOf<Reference>()
        var candidateOffset = 0
        for (candidate in candidates) {
            val leading = candidate.indexOfFirst { !it.isWhitespace() }
            if (leading < 0) return emptyList()
            val content = candidate.substring(leading).trimEnd()
            val separator = content.indexOfFirst { it.isWhitespace() }
            val urlEnd = if (separator < 0) content.length else separator
            val url = content.substring(0, urlEnd)
            val descriptor = if (separator < 0) "" else content.substring(separator).trim()
            if (url.isBlank() || (descriptor.isNotEmpty() && !isValidSrcsetDescriptor(descriptor)) ||
                (candidates.size > 1 && descriptor.isEmpty())
            ) return emptyList()
            val start = valueOffset + candidateOffset + leading
            references += Reference(
                url, start, start + url.length, srcsetReplacement = replacement,
            )
            candidateOffset += candidate.length + 1
        }
        return references
    }

    private fun isValidSrcsetDescriptor(value: String): Boolean {
        if (!srcsetDescriptor.matches(value)) return false
        return if (value.endsWith('w')) {
            value.dropLast(1).toLongOrNull()?.let { it > 0L } == true
        } else {
            value.dropLast(1).toDoubleOrNull()?.let { it > 0.0 && it.isFinite() } == true
        }
    }

    private data class ContainerLine(val content: String, val quoteDepth: Int)

    /** Strip CommonMark blockquote markers while retaining the remaining indentation. */
    private fun stripBlockQuotePrefix(line: String): ContainerLine {
        var cursor = 0
        var quoteDepth = 0
        while (cursor < line.length) {
            val start = cursor
            while (cursor < line.length && line[cursor] == ' ' && cursor - start < 4) cursor++
            val indent = cursor - start
            if (indent > 3 || cursor >= line.length || line[cursor] != '>') {
                cursor = start
                break
            }
            quoteDepth++
            cursor++
            if (cursor < line.length && (line[cursor] == ' ' || line[cursor] == '\t')) cursor++
        }
        return ContainerLine(line.substring(cursor), quoteDepth)
    }

    private fun isFenceStart(content: String): Boolean {
        val indent = content.takeWhile { it == ' ' }.length
        if (indent > 3) return false
        val candidate = content.drop(indent)
        val marker = candidate.firstOrNull() ?: return false
        return (marker == 96.toChar() || marker == '~') && candidate.takeWhile { it == marker }.length >= 3
    }

    private fun referenceDefinitions(markdown: String): Map<String, Definition> {
        val definitions = linkedMapOf<String, Definition>()
        val source = markdown.lineSequence().iterator()
        val buffered = ArrayDeque<String>()
        fun ensure(offset: Int): Boolean {
            while (buffered.size <= offset && source.hasNext()) buffered.addLast(source.next())
            return buffered.size > offset
        }
        fun peek(offset: Int): String? = if (ensure(offset)) buffered.elementAt(offset) else null
        fun consume(count: Int) {
            repeat(count) { if (buffered.isNotEmpty()) buffered.removeFirst() }
        }

        var fenceCharacter: Char? = null
        var fenceLength = 0
        var fenceQuoteDepth = 0
        while (ensure(0)) {
            val container = stripBlockQuotePrefix(buffered.first())
            val indent = container.content.takeWhile { it == ' ' }.length
            val content = container.content

            if (fenceCharacter != null) {
                // A fenced block inside a blockquote ends when the quote container ends.
                if (container.quoteDepth < fenceQuoteDepth) {
                    fenceCharacter = null
                    fenceLength = 0
                    fenceQuoteDepth = 0
                } else {
                    if (container.quoteDepth == fenceQuoteDepth && indent <= 3) {
                        val fenceLine = content.drop(indent)
                        val run = fenceLine.takeWhile { it == fenceCharacter }.length
                        if (run >= fenceLength && fenceLine.drop(run).isBlank()) {
                            fenceCharacter = null
                            fenceLength = 0
                            fenceQuoteDepth = 0
                        }
                    }
                    consume(1)
                    continue
                }
            }

            val fenceLine = content.drop(indent)
            if (indent <= 3 && fenceLine.isNotEmpty()) {
                val marker = fenceLine.first()
                if (marker == 96.toChar() || marker == '~') {
                    val run = fenceLine.takeWhile { it == marker }.length
                    if (run >= 3) {
                        fenceCharacter = marker
                        fenceLength = run
                        fenceQuoteDepth = container.quoteDepth
                        consume(1)
                        continue
                    }
                }
            }

            val sameLine = referenceDefinition.matchEntire(content)
            val labelOnly = if (sameLine == null) referenceDefinitionLabel.matchEntire(content) else null
            if (sameLine == null && labelOnly == null) {
                consume(1)
                continue
            }

            val label = normalizeLabel(sameLine?.groupValues?.get(1) ?: labelOnly!!.groupValues[1])
            if (label.isEmpty()) {
                consume(1)
                continue
            }

            var rawDestination: String
            var titleSuffix: String? = null
            var consumed = 1
            if (sameLine != null) {
                rawDestination = sameLine.groupValues[2]
                titleSuffix = sameLine.groups[3]?.value
                if (titleSuffix == null && referenceQuotedTitle.matches(rawDestination)) {
                    consume(1)
                    continue
                }
            } else {
                val destinationLine = peek(1)?.let(::stripBlockQuotePrefix)
                if (destinationLine == null || destinationLine.quoteDepth != container.quoteDepth ||
                    isFenceStart(destinationLine.content)
                ) {
                    consume(1)
                    continue
                }
                val destinationMatch = referenceDestination.matchEntire(destinationLine.content)
                if (destinationMatch == null || referenceQuotedTitle.matches(destinationMatch.groupValues[1])) {
                    consume(1)
                    continue
                }
                rawDestination = destinationMatch.groupValues[1]
                titleSuffix = destinationMatch.groups[2]?.value
                consumed = 2
            }

            // CommonMark permits the title on the line after the destination.
            if (titleSuffix == null) {
                val titleLine = peek(consumed)?.let(::stripBlockQuotePrefix)
                if (titleLine != null && titleLine.quoteDepth == container.quoteDepth) {
                    val titleIndent = titleLine.content.takeWhile { it == ' ' }.length
                    val title = titleLine.content.drop(titleIndent)
                    if (titleIndent <= 3 && referenceTitle.matches(title)) {
                        titleSuffix = " $title"
                        consumed++
                    }
                }
            }

            if (!definitions.containsKey(label)) {
                val destination = if (rawDestination.startsWith("<") && rawDestination.endsWith(">")) {
                    rawDestination.substring(1, rawDestination.length - 1)
                } else rawDestination
                if (destination.isNotBlank()) definitions[label] = Definition(destination, titleSuffix)
            }
            consume(consumed)
        }
        return definitions
    }

    private fun normalizeLabel(value: String): String =
        value.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
}

/** Bounded Markdown and HTML image capture; only eligible HTTPS raster assets are persisted. */
internal object OfflineImagePolicy {
    const val MAX_SOURCE = 750_000
    const val MAX_IMAGES = 6
    const val MAX_IMAGE_BYTES = 4 * 1024 * 1024
    const val MAX_TOTAL_BYTES = 24 * 1024 * 1024


    private val explicitScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    fun eligibleUrl(reference: String): Boolean {
        if (reference.length > 8192 || reference.any(Char::isWhitespace)) return false
        val url = reference.toHttpUrlOrNull() ?: return false
        return url.isHttps && url.port == 443 && url.username.isEmpty() && url.password.isEmpty()
    }

    /** Decode HTML character references for URL semantics without changing the raw storage key. */
    private fun decodedReference(reference: String): String? {
        if (reference.isBlank() || reference.length > 8192) return null
        // Protect literal angle brackets so Html.fromHtml treats the value as text, not markup.
        val protected = reference.replace("<", "&lt;").replace(">", "&gt;")
        val decoded = if ('&' in protected) {
            Html.fromHtml(protected, Html.FROM_HTML_MODE_LEGACY).toString()
        } else protected
        return decoded.takeIf {
            it.isNotBlank() && it.length <= 8192 && !it.any(Char::isWhitespace) && !it.startsWith("#")
        }
    }

    private fun hasSupportedSyntax(reference: String): Boolean {
        val absolute = reference.toHttpUrlOrNull()
        return if (absolute != null) eligibleUrl(reference) else !explicitScheme.containsMatchIn(reference)
    }

    /** Syntax gate for a raw Markdown/HTML key; receiver still resolves it against the article URL. */
    fun supportedReferenceSyntax(reference: String): Boolean =
        decodedReference(reference)?.let(::hasSupportedSyntax) == true

    /** Resolve an entity-decoded destination without ever upgrading HTTP or accepting non-HTTP schemes. */
    fun resolveUrl(reference: String, baseUrl: String? = null): String? {
        val decoded = decodedReference(reference) ?: return null
        if (!hasSupportedSyntax(decoded)) return null
        val absolute = decoded.toHttpUrlOrNull()
        val resolved = if (absolute != null) absolute else {
            if (explicitScheme.containsMatchIn(decoded)) return null
            val base = baseUrl?.takeIf(::eligibleUrl)?.toHttpUrlOrNull() ?: return null
            base.resolve(decoded) ?: return null
        }
        return resolved.toString().takeIf(::eligibleUrl)
    }

    fun publicAddress(address: InetAddress): Boolean = PublicNetworkAddressPolicy.isPublic(address)

    fun references(markdown: String, baseUrl: String? = null): List<String> =
        MarkdownMediaReferences.inline(markdown).map { it.reference }
            .filter { resolveUrl(it, baseUrl) != null }.distinct()

    fun rasterMime(bytes: ByteArray): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth !in 1..8192 || bounds.outHeight !in 1..8192 ||
            bounds.outWidth.toLong() * bounds.outHeight > 24_000_000) return null
        return bounds.outMimeType?.takeIf { it in setOf("image/png", "image/jpeg", "image/webp", "image/gif") }
    }
}

/** OkHttp 4.x exposes a regular interface, not a SAM constructor.
 * Reject a mixed public/private answer as a whole, before connecting.
 */
internal class PublicMediaDns(private val upstream: Dns = Dns.SYSTEM) : Dns by PublicNetworkDns(upstream)

internal class OfflineImageFetcher {
    private val client = OkHttpClient.Builder()
        .dns(PublicMediaDns())
        .proxy(Proxy.NO_PROXY)
        .followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun fetch(reference: String, limit: Int): SyncLocalImage? = withContext(Dispatchers.IO) {
        require(limit in 1..OfflineImagePolicy.MAX_IMAGE_BYTES)
        if (!OfflineImagePolicy.eligibleUrl(reference)) return@withContext null
        var current = reference.toHttpUrlOrNull() ?: return@withContext null
        repeat(4) { redirect ->
            currentCoroutineContext().ensureActive()
            // Literal IPs must also be checked, since some clients bypass DNS for them.
            val host = current.host
            if (host.contains(':') || host.all { it.isDigit() || it == '.' }) {
                if (!OfflineImagePolicy.publicAddress(InetAddress.getByName(host))) return@withContext null
            }
            val request = Request.Builder().url(current)
                .header("Accept", "image/png,image/jpeg,image/webp,image/gif,image/svg+xml")
                .header("User-Agent", "Folio/1.0 (Android)")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code in setOf(301, 302, 303, 307, 308)) {
                    if (redirect == 3) return@withContext null
                    val next = response.header("Location")?.let(current::resolve) ?: return@withContext null
                    if (!OfflineImagePolicy.eligibleUrl(next.toString())) return@withContext null
                    current = next
                    return@use
                }
                if (!response.isSuccessful) return@withContext null
                val body = response.body ?: return@withContext null
                val declared = body.contentType()?.let { (it.type + "/" + it.subtype).lowercase(Locale.ROOT) }
                val responseLimit = when (declared) {
                    "image/svg+xml" -> minOf(limit, SvgRasterizer.MAX_SOURCE_BYTES)
                    "image/png", "image/jpeg", "image/webp", "image/gif" -> limit
                    else -> return@withContext null
                }
                if (body.contentLength() > responseLimit) return@withContext null
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                body.byteStream().use { input ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer, 0, minOf(buffer.size, responseLimit - out.size() + 1))
                        if (n < 0) break
                        if (out.size() + n > responseLimit) return@withContext null
                        out.write(buffer, 0, n)
                    }
                }
                return@withContext decodeFetchedMedia(reference, declared, out.toByteArray())
            }
        }
        null
    }

    internal companion object {
        fun decodeFetchedMedia(reference: String, declaredMime: String, bytes: ByteArray): SyncLocalImage? {
            if (reference.isBlank() || bytes.isEmpty()) return null
            return when (declaredMime.lowercase(Locale.ROOT)) {
                "image/svg+xml" -> SvgRasterizer.rasterize(bytes)?.let {
                    SyncLocalImage(reference, "image/png", it)
                }
                "image/png", "image/jpeg", "image/webp", "image/gif" -> {
                    val mime = OfflineImagePolicy.rasterMime(bytes) ?: return null
                    if (mime != declaredMime.lowercase(Locale.ROOT)) null
                    else SyncLocalImage(reference, mime, bytes)
                }
                else -> null
            }
        }
    }
}

/** A local-file observation of supported references, not a promise of full offline reading. */
internal data class OfflineImageAvailability(val eligible: Int, val present: Int, val pending: Boolean)

internal suspend fun inspectOfflineImages(
    store: SyncMediaStore, articleId: String, markdown: String, pending: Boolean,
    baseUrl: String? = null,
): OfflineImageAvailability? = withContext(Dispatchers.IO) {
    val refs = OfflineImagePolicy.references(markdown, baseUrl)
    if (refs.isEmpty()) return@withContext null
    var present = 0
    for (ref in refs) {
        currentCoroutineContext().ensureActive()
        if (store.resolveFile(articleId, ref) != null) present++
    }
    OfflineImageAvailability(refs.size, present, pending)
}

internal data class OfflineImageReport(val eligible: Int, val present: Int, val downloaded: Int)

/** Independent from text capture: bounded attempts, existing local copies win.
 * Report covers eligible inline images only, not overall offline completeness.
 */
internal class OfflineImageCapture(
    private val store: SyncMediaStore,
    private val fetch: suspend (String, Int) -> SyncLocalImage? = OfflineImageFetcher()::fetch,
) {
    internal suspend fun persistImage(articleId: String, image: SyncLocalImage): Boolean =
        store.saveCaptured(articleId, image)

    suspend fun prepare(
        articleId: String, markdown: String, round: Int = 0, baseUrl: String? = null,
        persist: suspend (String, SyncLocalImage) -> Boolean = store::saveCaptured,
    ): OfflineImageReport = withContext(Dispatchers.IO) {
        require(round >= 0)
        val refs = OfflineImagePolicy.references(markdown, baseUrl)
        var present = 0
        var downloaded = 0
        var attempts = 0
        var remaining = OfflineImagePolicy.MAX_TOTAL_BYTES
        // Rotate the starting reference each round. A failed early image
        // cannot monopolize all six attempts on every retry.
        val start = if (refs.isEmpty()) 0 else
            ((round.toLong() * OfflineImagePolicy.MAX_IMAGES) % refs.size).toInt()
        for (offset in refs.indices) {
            val reference = refs[(start + offset) % refs.size]
            currentCoroutineContext().ensureActive()
            if (store.resolveFile(articleId, reference) != null) { present++; continue }
            if (attempts >= OfflineImagePolicy.MAX_IMAGES || remaining <= 0) continue
            attempts++
            val limit = minOf(remaining, OfflineImagePolicy.MAX_IMAGE_BYTES)
            val fetchUrl = OfflineImagePolicy.resolveUrl(reference, baseUrl) ?: continue
            // Charge the full attempt budget, even on failure, bounding total received bytes.
            remaining -= limit
            try {
                val image = fetch(fetchUrl, limit) ?: continue
                if (image.originalRef != fetchUrl || image.bytes.size !in 1..limit ||
                    OfflineImagePolicy.rasterMime(image.bytes) != image.mimeType) continue
                // The raw Markdown reference is the stable local/sync key; only network I/O uses
                // the resolved absolute URL.
                if (persist(articleId, image.copy(originalRef = reference))) downloaded++
                if (store.resolveFile(articleId, reference) != null) present++
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) { /* text remains available; missing media is not success */ }
        }
        OfflineImageReport(refs.size, present, downloaded)
    }
}
