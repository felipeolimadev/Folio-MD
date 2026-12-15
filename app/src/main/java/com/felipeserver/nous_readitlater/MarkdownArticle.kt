package com.felipeserver.nous_readitlater

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import com.mikepenz.markdown.coil3.Coil3ImageTransformerImpl
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.rememberMarkdownState
import androidx.compose.ui.text.font.FontFamily
import com.nous.designsystem.ui.theme.FrauncesText
import com.nous.designsystem.ui.theme.FrauncesDisplay
import com.nous.designsystem.ui.theme.Outfit
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swmansion.enriched.markdown.compose.EnrichedMarkdownText
import com.swmansion.enriched.markdown.compose.material3.rememberMaterialMarkdownStyle
import com.felipeserver.nous_readitlater.sync.SyncMediaStore

internal enum class MarkdownRenderer(val storedValue: String, val label: String) {
    ENRICHED("enriched", "Enriched"),
    MIKEPENZ("mikepenz", "Compose MP");

    companion object {
        fun fromStoredValue(value: String): MarkdownRenderer =
            entries.firstOrNull { it.storedValue == value } ?: ENRICHED
    }
}

internal enum class ReaderLineSpacing(
    val storedValue: String,
    val label: String,
    val multiplier: Float,
) {
    Compact("compact", "Compacto", 1.38f),
    Comfortable("comfortable", "Confortável", 1.56f),
    Wide("wide", "Amplo", 1.78f);

    companion object {
        fun fromStoredValue(value: String?): ReaderLineSpacing =
            entries.firstOrNull { it.storedValue == value } ?: Comfortable
    }
}

internal fun stripRedundantArticleLead(
    markdown: String,
    articleTitle: String,
    articleAuthor: String?,
): String {
    val lines = markdown.replace("\r\n", "\n").lines()
    if (lines.isEmpty()) return markdown

    val normalizedTitle = normalizeComparisonText(articleTitle)
    val normalizedAuthor = articleAuthor?.let(::normalizeComparisonText).orEmpty()
    val kept = mutableListOf<String>()
    var inLeadZone = true
    var seenSubstantiveParagraph = false
    var removedTitle = false

    var index = 0
    while (index < lines.size) {
        val rawLine = lines[index]
        val trimmed = rawLine.trim()
        if (!inLeadZone) {
            kept.addAll(lines.subList(index, lines.size))
            break
        }
        if (trimmed.isEmpty()) {
            if (kept.isNotEmpty()) kept.add(rawLine)
            index++
            continue
        }
        val nextTrimmed = lines.getOrNull(index + 1)?.trim().orEmpty()
        val isStructuralBreak = trimmed.startsWith("![") ||
            trimmed.startsWith(">") ||
            trimmed.startsWith("```") ||
            trimmed.startsWith("##")
        if (isStructuralBreak) {
            inLeadZone = false
            kept.add(rawLine)
            index++
            continue
        }

        val plainLine = stripMarkdownFormatting(trimmed)
        val normalizedLine = normalizeComparisonText(plainLine)

        // Remove duplicated top H1/title once, before any body paragraph appears.
        val isSetextH1 = nextTrimmed.length >= 3 && nextTrimmed.all { it == '=' }
        val isTitleDuplicate = !removedTitle && !seenSubstantiveParagraph && (
            trimmed.startsWith("# ") ||
                isSetextH1 ||
                (normalizedTitle.isNotBlank() && normalizedLine == normalizedTitle)
            ) && (
            normalizedTitle.isBlank() ||
                normalizedLine == normalizedTitle ||
                normalizedLine.contains(normalizedTitle) ||
                normalizedTitle.contains(normalizedLine)
            )
        if (isTitleDuplicate) {
            removedTitle = true
            index += if (isSetextH1) 2 else 1
            continue
        }

        // Remove redundant CMS byline and publish/update timestamps in the opening lead zone.
        val isByline = isLeadByline(plainLine, normalizedAuthor)
        val isTimestamp = isLeadTimestamp(plainLine)
        if (isByline || isTimestamp) {
            index++
            continue
        }

        seenSubstantiveParagraph = true
        kept.add(rawLine)
        if (plainLine.length > 220 || kept.count { it.isNotBlank() } >= 3) {
            inLeadZone = false
        }
        index++
    }

    return kept.joinToString("\n").trimStart('\n').ifBlank { markdown }
}

private fun normalizeComparisonText(text: String): String =
    text.lowercase()
        .replace(Regex("[\\p{Punct}]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun stripMarkdownFormatting(line: String): String =
    line.replace(Regex("^#+\\s+"), "")
        .replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), "")
        .replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .trim()

private fun isLeadByline(plainLine: String, normalizedAuthor: String): Boolean {
    if (plainLine.length > 90) return false
    val normalized = normalizeComparisonText(plainLine)
    val startsWithBylinePrefix = Regex("^(por|by)\\s+\\p{L}+", RegexOption.IGNORE_CASE).containsMatchIn(plainLine)
    if (startsWithBylinePrefix) return true
    return normalizedAuthor.isNotBlank() && normalized == normalizedAuthor
}

private fun isLeadTimestamp(plainLine: String): Boolean {
    if (plainLine.length > 72) return false
    val cleaned = plainLine.trim().trimStart('•', '-', '*', '|', '·').trim()
    val datePattern = Regex("^\\d{1,2}[./-]\\d{1,2}[./-]\\d{2,4}(\\s+(às|at|-)\\s+\\d{1,2}[:h]\\d{2})?$", RegexOption.IGNORE_CASE)
    val updatePattern = Regex("^(atualizado|publicado|updated|published)(\\s+(em|às|on|at))?\\s+.+$", RegexOption.IGNORE_CASE)
    return datePattern.matches(cleaned) || updatePattern.matches(cleaned)
}

@Composable
internal fun MarkdownArticle(
    markdown: String,
    renderer: MarkdownRenderer,
    modifier: Modifier = Modifier,
    useSerif: Boolean = true,
    fontSizeSp: Int = 17,
    lineSpacing: ReaderLineSpacing = ReaderLineSpacing.Comfortable,
    articleId: String? = null,
) {
    val context = LocalContext.current
    val renderMarkdown = remember(context, articleId, markdown) {
        android.os.Trace.beginSection("Folio:prepareMarkdown")
        try {
            stripInlineSvg(articleId?.let { SyncMediaStore(context).resolveMarkdown(it, markdown) } ?: markdown)
        } finally { android.os.Trace.endSection() }
    }
    val colorScheme = MaterialTheme.colorScheme
    val codeSurface = colorScheme.surfaceVariant
    val activeFontFamily = if (useSerif) FrauncesText else Outfit
    val headingFontFamily = if (useSerif) FrauncesDisplay else Outfit
    val clampedFontSize = fontSizeSp.coerceIn(14, 22)
    val computedLineHeight = (clampedFontSize * lineSpacing.multiplier).sp
    val typography = MaterialTheme.typography
    val bodyTypography = remember(typography.bodyLarge, activeFontFamily, clampedFontSize, computedLineHeight, colorScheme.onSurface) { typography.bodyLarge.copy(
        fontFamily = activeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = clampedFontSize.sp,
        lineHeight = computedLineHeight,
        color = colorScheme.onSurface,
    ) }
    val headingOneTypography = remember(typography.headlineLarge, headingFontFamily, clampedFontSize, colorScheme.onSurface) { typography.headlineLarge.copy(
        fontFamily = headingFontFamily,
        fontSize = (clampedFontSize + 9).sp,
        lineHeight = ((clampedFontSize + 9) * 1.28f).sp,
        fontWeight = FontWeight.SemiBold,
        color = colorScheme.onSurface,
    ) }
    val headingTwoTypography = remember(typography.titleLarge, headingFontFamily, clampedFontSize, colorScheme.onSurface) { typography.titleLarge.copy(
        fontFamily = headingFontFamily,
        fontSize = (clampedFontSize + 5).sp,
        lineHeight = ((clampedFontSize + 5) * 1.32f).sp,
        fontWeight = FontWeight.SemiBold,
        color = colorScheme.onSurface,
    ) }
    val headingThreeTypography = remember(typography.titleMedium, headingFontFamily, clampedFontSize, colorScheme.onSurface) { typography.titleMedium.copy(
        fontFamily = headingFontFamily,
        fontSize = (clampedFontSize + 2).sp,
        lineHeight = ((clampedFontSize + 2) * 1.36f).sp,
        fontWeight = FontWeight.SemiBold,
        color = colorScheme.onSurface,
    ) }
    val headingFourTypography = remember(typography.titleSmall, headingFontFamily, clampedFontSize, colorScheme.onSurface) { typography.titleSmall.copy(
        fontFamily = headingFontFamily,
        fontSize = (clampedFontSize + 1).sp,
        lineHeight = ((clampedFontSize + 1) * 1.36f).sp,
        color = colorScheme.onSurface,
    ) }
    val headingFiveTypography = remember(bodyTypography) { bodyTypography.copy(fontWeight = FontWeight.SemiBold) }
    val headingSixTypography = remember(bodyTypography) { bodyTypography.copy(fontWeight = FontWeight.Medium) }

    val materialMarkdownBase = rememberMaterialMarkdownStyle(colorScheme)
    val markdownStyle = remember(materialMarkdownBase, bodyTypography, headingOneTypography,
        headingTwoTypography, headingThreeTypography, headingFourTypography, headingFiveTypography,
        headingSixTypography, colorScheme, codeSurface) {
        materialMarkdownBase.merge {
        paragraph {
            fontSize = bodyTypography.fontSize
            fontFamily = bodyTypography.fontFamily
            fontWeight = bodyTypography.fontWeight
            lineHeight = bodyTypography.lineHeight
            color = colorScheme.onSurface
        }
        h1 {
            fontSize = headingOneTypography.fontSize
            fontFamily = headingOneTypography.fontFamily
            fontWeight = headingOneTypography.fontWeight
            lineHeight = headingOneTypography.lineHeight
            color = colorScheme.onSurface
        }
        h2 {
            fontSize = headingTwoTypography.fontSize
            fontFamily = headingTwoTypography.fontFamily
            fontWeight = headingTwoTypography.fontWeight
            lineHeight = headingTwoTypography.lineHeight
            color = colorScheme.onSurface
        }
        h3 {
            fontSize = headingThreeTypography.fontSize
            fontFamily = headingThreeTypography.fontFamily
            fontWeight = headingThreeTypography.fontWeight
            lineHeight = headingThreeTypography.lineHeight
            color = colorScheme.onSurface
        }
        h4 {
            fontSize = headingFourTypography.fontSize
            fontFamily = headingFourTypography.fontFamily
            fontWeight = headingFourTypography.fontWeight
            lineHeight = headingFourTypography.lineHeight
            color = colorScheme.onSurface
        }
        h5 {
            fontSize = headingFiveTypography.fontSize
            fontFamily = headingFiveTypography.fontFamily
            fontWeight = headingFiveTypography.fontWeight
            lineHeight = headingFiveTypography.lineHeight
            color = colorScheme.onSurface
        }
        h6 {
            fontSize = headingSixTypography.fontSize
            fontFamily = headingSixTypography.fontFamily
            fontWeight = headingSixTypography.fontWeight
            lineHeight = headingSixTypography.lineHeight
            color = colorScheme.onSurface
        }
        list {
            fontSize = bodyTypography.fontSize
            fontFamily = bodyTypography.fontFamily
            fontWeight = bodyTypography.fontWeight
            lineHeight = bodyTypography.lineHeight
            color = colorScheme.onSurface
            bulletColor = colorScheme.primary
            markerColor = colorScheme.primary
        }
        blockquote {
            fontSize = bodyTypography.fontSize
            fontFamily = bodyTypography.fontFamily
            lineHeight = bodyTypography.lineHeight
            color = colorScheme.onSurfaceVariant
            borderColor = colorScheme.primary
            backgroundColor = colorScheme.surfaceVariant
        }
        code {
            fontFamily = FontFamily.Monospace
            color = colorScheme.onSurface
            backgroundColor = codeSurface
            borderColor = colorScheme.outline
        }
        image {
            cornerRadius = 16.dp
        }
    }
    }
    val safeUriHandler = remember(context) { SafeArticleUriHandler { rawUrl ->
        val uri = Uri.parse(rawUrl)
        if ((uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) && !uri.host.isNullOrBlank()) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: ActivityNotFoundException) {
                // An unavailable URL handler should not interrupt reading.
            }
        }
    }

    }
    val onLinkClick = remember(safeUriHandler) { { rawUrl: String -> safeUriHandler.openUri(rawUrl) } }
    val isInspection = LocalInspectionMode.current

    CompositionLocalProvider(LocalUriHandler provides safeUriHandler) {
        if (isInspection) {
            val previewTag = if (renderer == MarkdownRenderer.ENRICHED) "markdown-renderer-enriched" else "markdown-renderer-mikepenz"
            val blocks = renderMarkdown.replace("\r\n", "\n")
                .split(Regex("\n\\s*\n"))
                .map(String::trim)
                .filter(String::isNotBlank)
            Column(
                modifier = modifier.testTag(previewTag),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                blocks.forEach { block ->
                    when {
                        block.startsWith("# ") -> Text(
                            text = block.removePrefix("# ").trim(),
                            style = headingOneTypography,
                        )
                        block.startsWith("## ") -> Text(
                            text = block.removePrefix("## ").trim(),
                            style = headingTwoTypography,
                        )
                        block.startsWith(">") -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colorScheme.surfaceVariant)
                                .border(1.dp, colorScheme.outline, RoundedCornerShape(12.dp))
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(Modifier.width(3.dp).height(42.dp).clip(CircleShape).background(colorScheme.primary))
                            Text(
                                text = block.lines().joinToString(" ") { it.trimStart('>', ' ') },
                                style = bodyTypography.copy(color = colorScheme.onSurfaceVariant),
                            )
                        }
                        else -> Text(
                            text = block.replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1"),
                            style = bodyTypography,
                        )
                    }
                }
            }
        } else {
            when (renderer) {
                MarkdownRenderer.ENRICHED -> EnrichedMarkdownText(
                    markdown = renderMarkdown,
                    style = markdownStyle,
                    modifier = modifier.testTag("markdown-renderer-enriched"),
                    onLinkClick = onLinkClick,
                )
                MarkdownRenderer.MIKEPENZ -> {
                    val mikepenzTypography = remember(typography, bodyTypography, headingOneTypography, headingTwoTypography, headingThreeTypography, headingFourTypography) { typography.copy(
                        bodyLarge = bodyTypography,
                        bodyMedium = bodyTypography,
                        bodySmall = bodyTypography,
                        headlineLarge = headingOneTypography,
                        headlineMedium = headingTwoTypography,
                        headlineSmall = headingThreeTypography,
                        titleLarge = headingTwoTypography,
                        titleMedium = headingThreeTypography,
                        titleSmall = headingFourTypography,
                    ) }
                    MaterialTheme(
                        colorScheme = colorScheme,
                        typography = mikepenzTypography,
                    ) {
                        Markdown(
                            markdownState = rememberMarkdownState(renderMarkdown, retainState = true),
                            modifier = modifier.testTag("markdown-renderer-mikepenz"),
                            imageTransformer = Coil3ImageTransformerImpl,
                        )
                    }
                }
            }
        }
    }
}

private class SafeArticleUriHandler(
    private val openHttpUrl: (String) -> Unit,
) : UriHandler {
    override fun openUri(uri: String) {
        val parsed = Uri.parse(uri)
        if ((parsed.scheme.equals("http", true) || parsed.scheme.equals("https", true)) && !parsed.host.isNullOrBlank()) {
            openHttpUrl(uri)
        }
    }
}