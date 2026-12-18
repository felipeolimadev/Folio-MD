package com.felipeserver.nous_readitlater

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import com.github.takahirom.roborazzi.*
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MarkdownSeparatorRenderingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lightThemeRendersSeparatorsAndKeepsInlineContent() = render(false, "light")
    @Test fun darkThemeRendersSeparatorsAndKeepsInlineContent() = render(true, "dark")

    private fun render(dark: Boolean, suffix: String) {
        val markdown = """
            Antes

            ___

            ---

            ***

            _ _ _

            \_\_\_

            _-*

            > Citação antes
            >
            > ___
            >
            > Citação depois

            foo__bar__baz

            Inline `___` permanece literal.

            ```md
            ___
            ```

            Depois
        """.trimIndent()
        val document = ReaderDocument(parseMarkdown(markdown), null)

        compose.setContent {
            FolioTheme(darkTheme = dark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("markdown-separator-root")) {
                    MarkdownArticle(
                        markdown = markdown,
                        renderer = MarkdownRenderer.MATERIAL,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        document = document,
                        managedDocument = true,
                    )
                }
            }
        }

        compose.onAllNodesWithTag("folio-markdown-horizontal-rule").assertCountEquals(5)
        compose.onNodeWithText("Antes").assertExists()
        compose.onNodeWithText("Depois").assertExists()
        compose.onNodeWithText("Inline ___ permanece literal.").assertExists()
        compose.onNodeWithText("foo__bar__baz").assertExists()
        compose.onNodeWithText("_-*").assertExists()
        compose.onNodeWithText("Citação antes").assertExists()
        compose.onNodeWithText("Citação depois").assertExists()

        val file = File("build/outputs/roborazzi/previews/markdown-separator-$suffix.png").absoluteFile
        file.parentFile?.mkdirs()
        compose.onNodeWithTag("markdown-separator-root").captureRoboImage(
            file,
            RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
    }
}
