package com.felipeserver.nous_readitlater

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.junit4.createComposeRule
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MarkdownSeparatorRenderingTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun markdownRulesRenderAsDividersAndInlineUnderscoresRemainContent() {
        val markdown = """
            Antes

            ___

            ---

            ***

            \\_\\_\\_

            foo__bar__baz

            Depois
        """.trimIndent()
        val document = ReaderDocument(parseMarkdown(markdown), null)

        compose.setContent {
            FolioTheme(darkTheme = false, reduceMotion = true) {
                MarkdownArticle(
                    markdown = markdown,
                    renderer = MarkdownRenderer.MATERIAL,
                    modifier = Modifier.fillMaxSize(),
                    document = document,
                    managedDocument = true,
                )
            }
        }

        compose.onAllNodesWithTag("folio-markdown-horizontal-rule").assertCountEquals(3)
        compose.onNodeWithText("Antes").assertExists()
        compose.onNodeWithText("Depois").assertExists()
    }
}
