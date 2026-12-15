package com.felipeserver.nous_readitlater

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MarkdownRendererTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun readerUsesOnlyComposeMp() {
        composeRule.onNodeWithContentDescription("Continuar lendo A arte de construir software que dura").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("markdown-renderer-mikepenz").assertExists()
        composeRule.onNodeWithContentDescription("Mais opções").performClick()
        composeRule.onNodeWithText("Enriched").assertDoesNotExist()
        composeRule.onNodeWithText("Compose MP").assertDoesNotExist()
    }
}
