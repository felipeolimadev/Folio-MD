package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class StructuredMarkdownMediaTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun codeExamplesRemainLiteralWhileTableImagesResolveAndSync() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SyncMediaStore(context, temporary.root)
        val real = "https://example.com/photo.png"
        val example = "file:///example-only.png"
        val fenced = "```markdown\n![example]($example)\n![real]($real)\n```"
        val inline = "`![literal]($example)`"
        val table = "| Image | Label |\n| --- | --- |\n| ![photo]($real) | sample |"
        val markdown = "$fenced\n\n$inline\n\n$table"
        store.saveRestored("article", real, "image/png", byteArrayOf(1, 2, 3))
        store.saveRestored("article", example, "image/png", byteArrayOf(4, 5, 6))
        val refs = MarkdownMediaReferences.inline(markdown)
        assertEquals(listOf(real), refs.map { it.reference })
        val local = requireNotNull(store.resolveReference("article", real))
        assertEquals("$fenced\n\n$inline\n\n" + table.replace(real, local),
            store.resolveMarkdown("article", markdown))
        assertEquals(listOf(real), store.localImages("article", markdown).map { it.originalRef })
        assertEquals(listOf(real), OfflineImagePolicy.references(markdown))
    }

    @Test fun replacementChangesDestinationNotIdenticalAltText() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SyncMediaStore(context, temporary.root)
        val ref = "https://example.com/diagram.png"
        store.saveRestored("article", ref, "image/png", byteArrayOf(1))
        val markdown = "![$ref](<$ref>)"
        val local = requireNotNull(store.resolveReference("article", ref))
        assertEquals("![$ref]($local)", store.resolveMarkdown("article", markdown))
    }
}
