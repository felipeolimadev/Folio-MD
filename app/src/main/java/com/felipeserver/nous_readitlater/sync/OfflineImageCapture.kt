package com.felipeserver.nous_readitlater.sync

import android.graphics.BitmapFactory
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
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/** Only actual image AST nodes; never scan code spans/fences as image markup. */
internal object MarkdownMediaReferences {
    data class Reference(val reference: String, val start: Int, val end: Int)

    private val inlineImage = Regex("!\\[([^]]*)]\\((<[^>]+>|(?:\\\\.|[^)])+)\\)")

    fun inline(markdown: String): List<Reference> {
        if (markdown.length > OfflineImagePolicy.MAX_SOURCE) return emptyList()
        val root = MarkdownParser(GFMFlavourDescriptor()).buildMarkdownTreeFromString(markdown)
        val stack = ArrayDeque<ASTNode>()
        val refs = mutableListOf<Reference>()
        stack.add(root)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            if (node.type == MarkdownElementTypes.IMAGE) {
                val source = markdown.substring(node.startOffset, node.endOffset)
                val destination = inlineImage.matchEntire(source)?.groups?.get(2) ?: continue
                val value = destination.value.removePrefix("<").removeSuffix(">")
                if (value.isNotBlank()) refs += Reference(value,
                    node.startOffset + destination.range.first,
                    node.startOffset + destination.range.last + 1)
            } else {
                node.children.asReversed().forEach(stack::addLast)
            }
        }
        return refs
    }
}

/** Initial deliberately bounded slice: inline HTTPS raster images only. */
internal object OfflineImagePolicy {
    const val MAX_SOURCE = 750_000
    const val MAX_IMAGES = 6
    const val MAX_IMAGE_BYTES = 4 * 1024 * 1024
    const val MAX_TOTAL_BYTES = 24 * 1024 * 1024


    fun eligibleUrl(reference: String): Boolean {
        if (reference.length > 8192 || reference.any(Char::isWhitespace)) return false
        val url = reference.toHttpUrlOrNull() ?: return false
        return url.isHttps && url.port == 443 && url.username.isEmpty() && url.password.isEmpty()
    }

    fun publicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
            address.isSiteLocalAddress || address.isMulticastAddress) return false
        val bytes = address.address.map { it.toInt() and 255 }
        return when (address) {
            is Inet4Address -> {
                val a = bytes[0]; val b = bytes[1]
                a in 1..223 && a != 127 && a != 10 &&
                    !(a == 169 && b == 254) &&
                    !(a == 192 && (b == 168 || (b == 0 && bytes[2] in listOf(0, 2)) ||
                        (b == 88 && bytes[2] == 99))) &&
                    !(a == 172 && b in 16..31) && !(a == 100 && b in 64..127) &&
                    !(a == 198 && b in 18..19) &&
                    !(a == 198 && b == 51 && bytes[2] == 100) &&
                    !(a == 203 && b == 0 && bytes[2] == 113)
            }
            // Conservative global unicast only; reject tunneling/transition and documentation prefixes.
            is Inet6Address -> bytes[0] in 0x20..0x3f &&
                !(bytes[0] == 0x20 && bytes[1] == 2) &&
                !(bytes[0] == 0x20 && bytes[1] == 1 &&
                    ((bytes[2] == 0 && bytes[3] == 0) ||
                    (bytes[2] == 0x0d && bytes[3] == 0xb8)))
            else -> false
        }
    }

    fun references(markdown: String): List<String> =
        MarkdownMediaReferences.inline(markdown).map { it.reference }
            .filter(::eligibleUrl).distinct()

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
internal class PublicMediaDns(private val upstream: Dns = Dns.SYSTEM) : Dns {
    override fun lookup(hostname: String): List<InetAddress> =
        upstream.lookup(hostname).also { addresses ->
            if (addresses.isEmpty() || addresses.any { !OfflineImagePolicy.publicAddress(it) }) {
                throw UnknownHostException("Non-public media destination")
            }
        }
}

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
                .header("Accept", "image/png,image/jpeg,image/webp,image/gif")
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
                val declared = body.contentType()?.let { "${it.type}/${it.subtype}" }
                if (declared !in setOf("image/png", "image/jpeg", "image/webp", "image/gif") ||
                    body.contentLength() > limit) return@withContext null
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                body.byteStream().use { input ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer, 0, minOf(buffer.size, limit - out.size() + 1))
                        if (n < 0) break
                        if (out.size() + n > limit) return@withContext null
                        out.write(buffer, 0, n)
                    }
                }
                val bytes = out.toByteArray()
                val mime = OfflineImagePolicy.rasterMime(bytes) ?: return@withContext null
                if (mime != declared) return@withContext null
                return@withContext SyncLocalImage(reference, mime, bytes)
            }
        }
        null
    }
}

/** A local-file observation of supported references, not a promise of full offline reading. */
internal data class OfflineImageAvailability(val eligible: Int, val present: Int, val pending: Boolean)

internal suspend fun inspectOfflineImages(
    store: SyncMediaStore, articleId: String, markdown: String, pending: Boolean,
): OfflineImageAvailability? = withContext(Dispatchers.IO) {
    val refs = OfflineImagePolicy.references(markdown)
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
        articleId: String, markdown: String, round: Int = 0,
        persist: suspend (String, SyncLocalImage) -> Boolean = store::saveCaptured,
    ): OfflineImageReport = withContext(Dispatchers.IO) {
        require(round >= 0)
        val refs = OfflineImagePolicy.references(markdown)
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
            // Charge the full attempt budget, even on failure, bounding total received bytes.
            remaining -= limit
            try {
                val image = fetch(reference, limit) ?: continue
                if (image.originalRef != reference || image.bytes.size !in 1..limit ||
                    OfflineImagePolicy.rasterMime(image.bytes) != image.mimeType) continue
                if (persist(articleId, image)) downloaded++
                if (store.resolveFile(articleId, reference) != null) present++
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) { /* text remains available; missing media is not success */ }
        }
        OfflineImageReport(refs.size, present, downloaded)
    }
}
