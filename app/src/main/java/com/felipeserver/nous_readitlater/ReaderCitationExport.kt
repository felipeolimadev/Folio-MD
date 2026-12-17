package com.felipeserver.nous_readitlater

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.data.SharedInputParser
import com.nous.designsystem.ui.glass.GlassTextAction

internal fun buildReaderCitationText(
    quote: String,
    title: String,
    author: String?,
    url: String?,
): String {
    val normalizedTitle = title.trim().replace(Regex("\\s+"), " ").ifBlank { "Artigo sem título" }
    val normalizedAuthor = author?.trim()?.replace(Regex("\\s+"), " ")?.takeIf(String::isNotBlank)
    val safeUrl = url?.let { SharedInputParser.validatedHttpUrl(it) }
    val source = buildString {
        if (normalizedAuthor != null) append(normalizedAuthor).append(". ")
        append(normalizedTitle).append('.')
        if (safeUrl != null) append('\n').append(safeUrl)
    }
    val selectedQuote = quote.trim()
    return if (selectedQuote.isBlank()) source else "“$selectedQuote”\n\n$source"
}

internal fun readerCitationShareIntent(citation: String): Intent? {
    val text = citation.trim().takeIf(String::isNotBlank) ?: return null
    return Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
}

internal fun shareReaderCitation(
    context: Context,
    quote: String,
    title: String,
    author: String?,
    url: String?,
): Boolean {
    val share = readerCitationShareIntent(buildReaderCitationText(quote, title, author, url)) ?: return false
    val chooser = Intent.createChooser(share, "Compartilhar citação")
    if (!context.hasActivityBase()) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        context.startActivity(chooser)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

private fun Context.hasActivityBase(): Boolean {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return true
        val next = current.baseContext
        if (next === current) break
        current = next
    }
    return current is Activity
}

@Composable
internal fun ReaderCitationShareAction(
    enabled: Boolean,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        GlassTextAction(
            "Compartilhar citação",
            onShare,
            enabled = enabled,
            accent = FolioPalette.Olive,
        )
        Text(
            "Compartilha somente o trecho e a fonte; sua nota privada não é incluída.",
            style = MaterialTheme.typography.bodySmall,
            color = FolioPalette.Secondary,
        )
    }
}

@Preview(name = "Compartilhar citação · claro", showBackground = true, widthDp = 393)
@Composable
private fun ReaderCitationShareActionLightPreview() {
    FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
        androidx.compose.material3.Surface(color = FolioPalette.Canvas) {
            ReaderCitationShareAction(enabled = true, onShare = {})
        }
    }
}

@Preview(name = "Compartilhar citação · escuro", showBackground = true, widthDp = 393, uiMode = 32)
@Composable
private fun ReaderCitationShareActionDarkPreview() {
    FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
        androidx.compose.material3.Surface(color = FolioPalette.Canvas) {
            ReaderCitationShareAction(enabled = true, onShare = {})
        }
    }
}
