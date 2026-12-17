package com.felipeserver.nous_readitlater.sync

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Xml
import com.caverock.androidsvg.SVG
import com.caverock.androidsvg.SVGExternalFileResolver
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Converts a deliberately restricted, static SVG subset to PNG before it enters offline storage.
 *
 * The sync contract remains raster-only. SVG is never persisted or sent to Drive as active markup.
 */
internal object SvgRasterizer {
    const val MAX_SOURCE_BYTES = 1024 * 1024
    const val MAX_OUTPUT_BYTES = 4 * 1024 * 1024

    private const val MAX_DIMENSION = 1280
    private const val MAX_PIXELS = MAX_DIMENSION.toLong() * MAX_DIMENSION
    private const val MAX_ELEMENTS = 4096
    private const val MAX_DEPTH = 32
    private const val MAX_ATTRIBUTES = 64
    private const val MAX_TOTAL_ATTRIBUTES = 8192
    private const val MAX_ATTRIBUTE_LENGTH = 8192
    private const val MAX_TOTAL_ATTRIBUTE_CHARS = 512 * 1024
    private const val MAX_PATH_DATA_CHARS = 256 * 1024
    private const val MAX_TEXT_CHARS = 64 * 1024
    private const val SVG_NAMESPACE = "http://www.w3.org/2000/svg"
    private const val XLINK_NAMESPACE = "http://www.w3.org/1999/xlink"
    private const val XML_NAMESPACE = "http://www.w3.org/XML/1998/namespace"

    private val lock = Any()
    private val forbiddenElements = setOf(
        "script", "foreignobject", "image", "use", "filter",
        "set", "discard",
        "iframe", "object", "embed", "audio", "video",
    )
    private val urlFunction = Regex("""(?i)url\s*\(([^)]*)\)""")
    private val urlFunctionStart = Regex("""(?i)url\s*\(""")
    private val localId = Regex("""#[A-Za-z_][A-Za-z0-9_.:-]{0,255}""")
    private val forbiddenDeclaration = Regex("""(?is)<!\s*(?:DOCTYPE|ENTITY)\b""")
    private val safeEntities = setOf("amp", "lt", "gt", "apos", "quot")
    private val allowedNamespaces = setOf(SVG_NAMESPACE, XLINK_NAMESPACE, XML_NAMESPACE)

    private data class RootDimensions(val width: String?, val height: String?)

    init {
        synchronized(lock) {
            // AndroidSVG enables internal entity expansion by default; never allow it for web input.
            SVG.setInternalEntitiesEnabled(false)
            // The default resolver returns null for every external image, font and stylesheet.
            SVG.registerExternalFileResolver(SVGExternalFileResolver())
        }
    }

    fun rasterize(bytes: ByteArray): ByteArray? {
        if (bytes.size !in 1..MAX_SOURCE_BYTES) return null
        val source = decodeUtf8(bytes)?.removePrefix("\uFEFF") ?: return null
        val rootDimensions = preflight(source) ?: return null

        return synchronized(lock) {
            try {
                SVG.setInternalEntitiesEnabled(false)
                SVG.registerExternalFileResolver(SVGExternalFileResolver())
                val svg = SVG.getFromString(source)
                val ratio = documentAspectRatio(svg, rootDimensions) ?: return@synchronized null
                if (svg.documentViewBox == null) {
                    val intrinsicWidth = svg.documentWidth
                    val intrinsicHeight = svg.documentHeight
                    if (!intrinsicWidth.isFinite() || !intrinsicHeight.isFinite() ||
                        intrinsicWidth <= 0f || intrinsicHeight <= 0f
                    ) return@synchronized null
                    // Without a viewBox AndroidSVG renders in intrinsic user units. Add the
                    // equivalent viewBox before changing the output viewport so the drawing
                    // scales instead of remaining in the top-left at its original pixel size.
                    svg.setDocumentViewBox(0f, 0f, intrinsicWidth, intrinsicHeight)
                }
                for (longestSide in intArrayOf(MAX_DIMENSION, 1024, 768)) {
                    val width = if (ratio >= 1f) longestSide else (longestSide * ratio).roundToInt().coerceAtLeast(1)
                    val height = if (ratio >= 1f) (longestSide / ratio).roundToInt().coerceAtLeast(1) else longestSide
                    if (width > MAX_DIMENSION || height > MAX_DIMENSION ||
                        width.toLong() * height > MAX_PIXELS
                    ) continue
                    // AndroidSVG treats root width/height as the actual viewport, even when
                    // the supplied Canvas is larger. Normalize them to the bounded bitmap.
                    svg.setDocumentWidth(width.toFloat())
                    svg.setDocumentHeight(height.toFloat())
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    try {
                        svg.renderToCanvas(Canvas(bitmap))
                        val output = ByteArrayOutputStream()
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) continue
                        val png = output.toByteArray()
                        if (png.size in 1..MAX_OUTPUT_BYTES) return@synchronized png
                    } finally {
                        bitmap.recycle()
                    }
                }
                null
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun decodeUtf8(bytes: ByteArray): String? = try {
        StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (_: Exception) {
        null
    }

    private val dimensionNumber = Regex("""^[+-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?""")

    private fun hasNonPositiveDimension(value: String?): Boolean {
        val raw = value?.trim() ?: return false
        val number = dimensionNumber.find(raw)?.value?.toDoubleOrNull() ?: return true
        return !number.isFinite() || number <= 0.0
    }

    private fun documentAspectRatio(svg: SVG, root: RootDimensions): Float? {
        if (hasNonPositiveDimension(root.width) || hasNonPositiveDimension(root.height)) return null
        val percentageDimension = listOf(root.width, root.height)
            .any { it?.trim()?.endsWith('%') == true }
        val ratio = if (percentageDimension) {
            // AndroidSVG's Length.floatValue() exposes the numeric part of percentages. A
            // 100% × 100% viewport therefore looks square even when viewBox is not; use the
            // intrinsic viewBox ratio for percentage dimensions.
            val viewBox = svg.documentViewBox ?: return null
            val width = viewBox.width()
            val height = viewBox.height()
            if (!width.isFinite() || !height.isFinite() || width <= 0f || height <= 0f) return null
            width / height
        } else {
            svg.documentAspectRatio
        }
        if (!ratio.isFinite() || ratio <= 0f) return null
        return ratio.takeIf { it in 0.02f..50f }
    }

    private fun preflight(source: String): RootDimensions? {
        if (forbiddenDeclaration.containsMatchIn(source) ||
            source.contains("<?xml-stylesheet", ignoreCase = true)
        ) return null

        return try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            parser.setInput(StringReader(source))

            var depth = 0
            var elements = 0
            var textCharacters = 0
            var totalAttributes = 0
            var totalAttributeCharacters = 0
            var pathDataCharacters = 0
            var styleDepth = -1
            var rootSeen = false
            var rootClosed = false
            var rootWidth: String? = null
            var rootHeight: String? = null
            var event = parser.eventType

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        depth++
                        elements++
                        if (depth > MAX_DEPTH || elements > MAX_ELEMENTS) return null
                        val tag = parser.name.lowercase(Locale.ROOT)
                        val namespace = parser.namespace.orEmpty()
                        if (namespace.isNotEmpty() && namespace != SVG_NAMESPACE) return null
                        if (depth == 1) {
                            if (rootSeen || tag != "svg") return null
                            rootSeen = true
                        }
                        if (tag in forbiddenElements || tag.startsWith("fe") || tag.startsWith("animate")) return null
                        if (parser.attributeCount > MAX_ATTRIBUTES) return null
                        totalAttributes += parser.attributeCount
                        if (totalAttributes > MAX_TOTAL_ATTRIBUTES) return null

                        for (index in 0 until parser.attributeCount) {
                            val name = parser.getAttributeName(index).lowercase(Locale.ROOT)
                            val prefix = parser.getAttributePrefix(index)?.lowercase(Locale.ROOT)
                            val namespace = parser.getAttributeNamespace(index).orEmpty()
                            val value = parser.getAttributeValue(index).orEmpty()
                            if (depth == 1 && prefix == null) {
                                when (name) {
                                    "width" -> rootWidth = value
                                    "height" -> rootHeight = value
                                }
                            }
                            if (value.length > MAX_ATTRIBUTE_LENGTH) return null
                            totalAttributeCharacters += name.length + value.length
                            if (totalAttributeCharacters > MAX_TOTAL_ATTRIBUTE_CHARS) return null
                            if (name == "d" || name == "points") {
                                pathDataCharacters += value.length
                                if (pathDataCharacters > MAX_PATH_DATA_CHARS) return null
                            }

                            if (prefix == "xmlns" || (prefix == null && name == "xmlns")) {
                                if (value !in allowedNamespaces) return null
                                continue
                            }
                            if (namespace.isNotEmpty() && namespace !in allowedNamespaces) return null
                            if (namespace == XML_NAMESPACE && name == "base") return null
                            if (name.startsWith("on")) return null
                            if (name == "href" && !isLocalFragment(value)) return null
                            if (name == "style" && !isSafeCss(value)) return null
                            if (!hasOnlyLocalUrls(value)) return null
                        }
                        if (tag == "style") styleDepth = depth
                    }

                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("style", ignoreCase = true) && styleDepth == depth) {
                            styleDepth = -1
                        }
                        depth--
                        if (depth < 0) return null
                        if (depth == 0) rootClosed = true
                    }

                    XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
                        val text = parser.text.orEmpty()
                        textCharacters += text.length
                        if (textCharacters > MAX_TEXT_CHARS) return null
                        if (styleDepth >= 0 && !isSafeCss(text)) return null
                    }

                    XmlPullParser.DOCDECL, XmlPullParser.PROCESSING_INSTRUCTION -> return null
                    XmlPullParser.ENTITY_REF -> if (parser.name !in safeEntities) return null
                }
                event = parser.nextToken()
            }
            if (rootSeen && rootClosed && depth == 0) RootDimensions(rootWidth, rootHeight) else null
        } catch (_: Exception) {
            null
        }
    }

    private fun isLocalFragment(value: String): Boolean =
        localId.matches(value.trim())

    private fun isSafeCss(value: String): Boolean {
        val lower = value.lowercase(Locale.ROOT)
        if ('\\' in value || '@' in value || "expression(" in lower ||
            "javascript:" in lower || "behavior:" in lower || "-moz-binding" in lower
        ) return false
        return hasOnlyLocalUrls(value)
    }

    private fun hasOnlyLocalUrls(value: String): Boolean {
        // CSS comments and escapes can disguise a url() token from a simple scanner
        // (for example u/**/rl(...) or u\\72l(...)). Fail closed instead.
        if ('\\' in value || "/*" in value || "*/" in value) return false
        val matches = urlFunction.findAll(value).toList()
        if (urlFunctionStart.containsMatchIn(value) && matches.isEmpty()) return false
        return matches.all { match ->
            val target = match.groupValues[1].trim().removeSurrounding("\"").removeSurrounding("'")
            isLocalFragment(target)
        }
    }
}
