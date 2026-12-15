package com.felipeserver.nous_readitlater.ui

import android.app.Application
import android.widget.Magnifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.felipeserver.nous_readitlater.*
import com.mikepenz.markdown.model.parseMarkdown
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi", shadows = [SelectionTestMagnifierShadow::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FolioMarkdownSelectionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectionMenuSavesActualRenderedTextWithoutClipboard() {
        var quote: String? = null
        var menu: TextContextMenuDataProvider? = null
        val toolbar = object : TextContextMenuProvider {
            override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
                menu = dataProvider
                try { awaitCancellation() } finally { menu = null }
            }
        }
        val markdown = "**Neuralink**"
        val document = ReaderDocument(parseMarkdown(markdown), null)
        compose.setContent {
            FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
                CompositionLocalProvider(LocalTextContextMenuToolbarProvider provides toolbar) {
                    MarkdownArticle(markdown, MarkdownRenderer.MIKEPENZ, Modifier.fillMaxSize(),
                        document = document, managedDocument = true, onQuoteSelected = { quote = it })
                }
            }
        }
        compose.onNodeWithText("Neuralink").performTouchInput { longClick(center) }
        compose.waitUntil(timeoutMillis = 5000) { menu != null }
        compose.runOnIdle {
            val action = menu!!.data().components.filterIsInstance<TextContextMenuItem>()
                .single { it.label == "Salvar como nota" }
            action.onClick(object : TextContextMenuSession { override fun close() {} })
            assertEquals("Neuralink", quote)
        }
    }
}

// Robolectric 4.18.1 has no Magnifier shadow. Its Android 35 implementation
// creates a popup without a native Surface and throws on dismiss. Stub only
// the optical popup; the long press, selection, toolbar and action stay real.
@Implements(Magnifier::class)
class SelectionTestMagnifierShadow {
    @Implementation fun show(sourceCenterX: Float, sourceCenterY: Float) = Unit
    @Implementation fun show(sourceCenterX: Float, sourceCenterY: Float, magnifierCenterX: Float, magnifierCenterY: Float) = Unit
    @Implementation fun update() = Unit
    @Implementation fun dismiss() = Unit
}
