package com.felipeserver.nous_readitlater

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.sync.SyncMediaStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FolioImageExportTest {
    @Test fun shareUsesScopedFileProviderUriAndPreservesImageBytes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytes = pngBytes()
        val source = File(context.cacheDir, "folio-export-source.png").apply { writeBytes(bytes) }

        try {
            val shared = FolioImageExport(context).prepareShare(source.toURI().toString())

            assertNotNull(shared)
            assertEquals("content", shared!!.uri.scheme)
            assertEquals(context.packageName + ".fileprovider", shared.uri.authority)
            assertEquals("image/png", shared.mimeType)
            val sharedBytes = context.contentResolver.openInputStream(shared.uri)!!.use { it.readBytes() }
            assertArrayEquals(bytes, sharedBytes)
        } finally {
            source.delete()
        }
        Unit
    }

    @Test fun savePublishesImageInPicturesFolioWithoutPendingRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytes = pngBytes()
        val source = File(context.cacheDir, "folio-save-source.png").apply { writeBytes(bytes) }

        try {
            val saved = FolioImageExport(context).saveToGallery(source.toURI().toString())

            assertNotNull(saved)
            val cursor = context.contentResolver.query(
                saved!!,
                arrayOf(
                    android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                    android.provider.MediaStore.Images.Media.IS_PENDING,
                ),
                null,
                null,
                null,
            )
            assertNotNull(cursor)
            cursor!!.use {
                assertTrue(it.moveToFirst())
                assertEquals("Pictures/Folio", it.getString(0).trimEnd('/'))
                assertEquals(0, it.getInt(1))
            }
            val savedBytes = context.contentResolver.openInputStream(saved)!!.use { it.readBytes() }
            assertArrayEquals(bytes, savedBytes)
        } finally {
            source.delete()
        }
        Unit
    }

    @Test fun exportRejectsRelativeAndPrivateWebReferences() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SyncMediaStore(context)

        assertNull(store.readImageForExport("../images/private.png"))
        assertNull(store.readImageForExport("//127.0.0.1/private.png"))
        assertNull(store.readImageForExport("https://127.0.0.1/private.png"))
    }

    private fun pngBytes(): ByteArray {
        val bitmap = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(android.graphics.Color.rgb(64, 110, 92))
        return ByteArrayOutputStream().use { output ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            output.toByteArray()
        }
    }
}
