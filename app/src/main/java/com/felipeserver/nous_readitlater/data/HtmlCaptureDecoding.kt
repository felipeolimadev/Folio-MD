package com.felipeserver.nous_readitlater.data

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale

/** Bounded, conservative HTML charset sniffing; not a browser HTML parser. */
internal object HtmlCaptureDecoding {
    private const val SNIFF_BYTES = 1024
    private val charsetParameter = Regex(
        """(?:^|;)\s*charset\s*=\s*(?:"([^"]*)"|'([^']*)'|([^;\s]+))""",
        RegexOption.IGNORE_CASE,
    )
    private val tags = Regex(
        """<!--[\s\S]*?(?:-->|$)|<script\b[\s\S]*?(?:</script\s*>|$)|<style\b[\s\S]*?(?:</style\s*>|$)|<body\b[^>]*>|<meta\b(?:[^>"']|"[^"]*"|'[^']*')*>""",
        RegexOption.IGNORE_CASE,
    )
    private val attributes = Regex(
        """([^\s=/"'<>]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>]+)))?""",
    )
    private val western = Charset.forName("windows-1252")

    fun isRedirect(status: Int): Boolean = status in setOf(301, 302, 303, 307, 308)

    fun requireCompleteResponse(status: Int, contentRange: String?, retryAfter: String?) {
        if (status !in 200..299 || status in setOf(204, 205, 206)) {
            throw CaptureHttpException(status, retryAfter)
        }
        require(contentRange.isNullOrBlank()) { "O site retornou apenas parte da página." }
    }

    fun decode(bytes: ByteArray, contentType: String): String {
        val bom = when {
            starts(bytes, 0xef, 0xbb, 0xbf) -> Charsets.UTF_8 to 3
            starts(bytes, 0xff, 0xfe) -> Charsets.UTF_16LE to 2
            starts(bytes, 0xfe, 0xff) -> Charsets.UTF_16BE to 2
            else -> null
        }
        val html = if (bom != null) {
            strict(bytes, bom.first, bom.second)
        } else {
            val declared = charsetLabel(contentType)?.let(::resolve)
                ?: sniff(bytes)?.let(::resolveMeta)
            if (declared != null) strict(bytes, declared)
            else try {
                strict(bytes, Charsets.UTF_8)
            } catch (_: CharacterCodingException) {
                // Only undeclared input falls back to the conventional Western
                // HTML encoding. Never silently reinterpret a supported explicit label.
                strict(bytes, western)
            }
        }
        require(html.isNotBlank() && '\u0000' !in html) { "A página não contém HTML legível." }
        return html
    }

    private fun starts(bytes: ByteArray, vararg prefix: Int) =
        bytes.size >= prefix.size && prefix.indices.all { (bytes[it].toInt() and 0xff) == prefix[it] }

    private fun strict(bytes: ByteArray, charset: Charset, offset: Int = 0): String =
        charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes, offset, bytes.size - offset)).toString()

    private fun charsetLabel(value: String): String? =
        charsetParameter.find(value)?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }

    private fun resolve(label: String): Charset? {
        val name = label.trim().lowercase(Locale.ROOT)
        if (name in setOf("iso-8859-1", "iso8859-1", "latin1", "latin-1", "us-ascii", "ascii", "cp1252")) return western
        // Disallow stateful/exotic encodings and encodings that are not intended
        // for HTML. Keep common installed Java encodings only.
        if (name !in setOf("utf-8", "utf8", "utf-16", "utf-16le", "utf-16be",
                "windows-1250", "windows-1251", "windows-1252", "windows-1253",
                "windows-1254", "windows-1255", "windows-1256", "windows-1257",
                "windows-1258", "iso-8859-2", "iso-8859-5", "iso-8859-7",
                "iso-8859-8", "iso-8859-9", "iso-8859-15", "shift_jis", "shift-jis",
                "windows-31j", "euc-jp", "euc-kr", "gbk", "gb18030", "big5", "koi8-r")) return null
        return runCatching { Charset.forName(name) }.getOrNull()
    }

    private fun resolveMeta(label: String): Charset? {
        val charset = resolve(label) ?: return null
        return if (charset.name().startsWith("UTF-16")) Charsets.UTF_8 else charset
    }

    private fun sniff(bytes: ByteArray): String? {
        val prefix = String(bytes, 0, minOf(bytes.size, SNIFF_BYTES), Charsets.ISO_8859_1)
        for (tag in tags.findAll(prefix)) {
            val raw = tag.value
            if (raw.startsWith("<body", ignoreCase = true)) return null
            if (!raw.startsWith("<meta", ignoreCase = true)) continue
            val attrs = linkedMapOf<String, String>()
            for (attr in attributes.findAll(raw.substring(5, raw.length - 1))) {
                attrs.putIfAbsent(attr.groupValues[1].lowercase(Locale.ROOT),
                    attr.groupValues.drop(2).firstOrNull { it.isNotEmpty() }.orEmpty())
            }
            attrs["charset"]?.takeIf { resolveMeta(it) != null }?.let { return it }
            if (attrs["http-equiv"].equals("content-type", ignoreCase = true)) {
                charsetLabel(attrs["content"].orEmpty())?.takeIf { resolveMeta(it) != null }?.let { return it }
            }
        }
        return null
    }
}
