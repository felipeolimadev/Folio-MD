package com.felipeserver.nous_readitlater

import android.app.Activity
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.widget.Toast

/**
 * External text tools are deliberately selection-scoped. Folio never submits the
 * article body, chooses a provider silently, or replaces the original Markdown.
 */
internal object ReaderTextActions {
    const val MAX_DEFINITION_QUERY_CHARS = 256
    const val MAX_TRANSLATION_SELECTION_CHARS = 4_000

    fun definitionSearchIntent(selection: String): Intent? {
        val text = selection.trim().replace(Regex("\\s+"), " ")
        if (text.isBlank() || text.length > MAX_DEFINITION_QUERY_CHARS) return null
        return Intent(Intent.ACTION_WEB_SEARCH)
            .putExtra(SearchManager.QUERY, "define $text")
    }

    fun translationIntent(selection: String): Intent? {
        val text = selection.trim()
        if (text.isBlank() || text.length > MAX_TRANSLATION_SELECTION_CHARS) return null
        return Intent(Intent.ACTION_PROCESS_TEXT)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_PROCESS_TEXT, text)
            .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
    }

    fun launchDefinitionSearch(context: Context, selection: String): Boolean =
        launch(
            context = context,
            intent = definitionSearchIntent(selection),
            chooserTitle = "Pesquisar definição",
            invalidMessage = "Selecione um termo ou trecho de até $MAX_DEFINITION_QUERY_CHARS caracteres.",
        )

    fun launchTranslation(context: Context, selection: String): Boolean =
        launch(
            context = context,
            intent = translationIntent(selection),
            chooserTitle = "Traduzir trecho",
            invalidMessage = "Selecione um trecho de até $MAX_TRANSLATION_SELECTION_CHARS caracteres.",
        )

    private fun launch(
        context: Context,
        intent: Intent?,
        chooserTitle: String,
        invalidMessage: String,
    ): Boolean {
        if (intent == null) {
            toast(context, invalidMessage)
            return false
        }
        val chooser = Intent.createChooser(intent, chooserTitle)
        if (!context.hasActivityBase()) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            toast(context, "Nenhum aplicativo compatível está disponível.")
            false
        } catch (_: SecurityException) {
            toast(context, "Não foi possível abrir o aplicativo selecionado.")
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

    private fun toast(context: Context, message: String) {
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
    }
}
