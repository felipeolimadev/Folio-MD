package com.felipeserver.nous_readitlater

import android.app.Application
import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.sync.SyncMediaStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowContentResolver
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FolioImageExportTest {
    private lateinit var context: Context
    private lateinit var mediaProvider: InMemoryMediaStoreProvider

    @Before fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mediaProvider = InMemoryMediaStoreProvider(
            File(context.cacheDir, "media-store-tests/${UUID.randomUUID()}"),
            shadowOf(context.contentResolver),
        )
        ShadowContentResolver.registerProviderInternal("media", mediaProvider)
    }

    @After fun tearDown() {
        mediaProvider.clear()
    }

    @Test fun shareUsesScopedFileProviderUriAndPreservesImageBytes() = runBlocking {
        val bytes = pngBytes()
        val source = sourceFile("folio-export-source.png", bytes)

        try {
            val sourceRef = source.toURI().toString()
            assertNotNull(
                "App-private source must be readable before sharing; parent=${source.parent}",
                SyncMediaStore(context).readImageForExport(sourceRef),
            )

            val authority = BuildConfig.APPLICATION_ID + ".fileprovider"
            assertEquals(BuildConfig.APPLICATION_ID, context.packageName)
            assertNotNull(
                "FileProvider must be registered for $authority",
                context.packageManager.resolveContentProvider(authority, PackageManager.GET_META_DATA),
            )
            val providerProbe = File(context.cacheDir, "shared-images/provider-probe.png").apply {
                parentFile?.mkdirs()
                writeBytes(bytes)
            }
            try {
                assertEquals("content", FileProvider.getUriForFile(context, authority, providerProbe).scheme)
            } finally {
                providerProbe.delete()
            }

            val shared = FolioImageExport(context).prepareShare(sourceRef)

            assertNotNull(shared)
            assertEquals("content", shared!!.uri.scheme)
            assertEquals(authority, shared.uri.authority)
            assertEquals("image/png", shared.mimeType)
            val sharedBytes = context.contentResolver.openInputStream(shared.uri)!!.use { it.readBytes() }
            assertArrayEquals(bytes, sharedBytes)
        } finally {
            source.delete()
            source.parentFile?.delete()
        }
        Unit
    }

    @Test fun savePublishesImageInPicturesFolioWithoutPendingRows() = runBlocking {
        val bytes = pngBytes()
        val source = sourceFile("folio-save-source.png", bytes)
        var saved: Uri? = null

        try {
            val sourceRef = source.toURI().toString()
            assertNotNull(
                "App-private source must be readable before gallery save; parent=${source.parent}",
                SyncMediaStore(context).readImageForExport(sourceRef),
            )

            saved = FolioImageExport(context).saveToGallery(sourceRef)

            assertNotNull("MediaStore publication must return a URI", saved)
            val savedUri = saved!!
            val cursor = context.contentResolver.query(
                savedUri,
                arrayOf(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    MediaStore.Images.Media.IS_PENDING,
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
            val savedBytes = context.contentResolver.openInputStream(savedUri)!!.use { it.readBytes() }
            assertArrayEquals(bytes, savedBytes)
        } finally {
            saved?.let { context.contentResolver.delete(it, null, null) }
            source.delete()
            source.parentFile?.delete()
        }
        Unit
    }

    @Test fun exportRejectsRelativeAndPrivateWebReferences() = runBlocking {
        val store = SyncMediaStore(context)

        assertNull(store.readImageForExport("../images/private.png"))
        assertNull(store.readImageForExport("//127.0.0.1/private.png"))
        assertNull(store.readImageForExport("https://127.0.0.1/private.png"))
    }

    private fun sourceFile(name: String, bytes: ByteArray): File {
        val directory = File(context.filesDir, "image-export-tests").apply { mkdirs() }
        return File(directory, name).apply { writeBytes(bytes) }
    }

    private fun pngBytes(): ByteArray {
        val bitmap = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(android.graphics.Color.rgb(64, 110, 92))
        return ByteArrayOutputStream().use { output ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            output.toByteArray()
        }
    }

    private class InMemoryMediaStoreProvider(
        private val root: File,
        private val resolver: ShadowContentResolver,
    ) : ContentProvider() {
        private data class Entry(val file: File, val values: ContentValues)
        private val entries = linkedMapOf<String, Entry>()
        private var nextId = 0L

        override fun onCreate(): Boolean = true

        override fun insert(uri: Uri, values: ContentValues?): Uri? {
            root.mkdirs()
            val id = ++nextId
            val result = ContentUris.withAppendedId(uri, id)
            val name = values?.getAsString(MediaStore.Images.Media.DISPLAY_NAME)
                ?.substringAfterLast('/')
                ?: "folio-$id.png"
            val file = File(root, name)
            val storedValues = ContentValues().apply { values?.let(::putAll) }
            entries[result.toString()] = Entry(file, storedValues)
            // Use actual file streams instead of emulated binder file descriptors.
            resolver.registerOutputStreamSupplier(result) { file.outputStream() }
            resolver.registerInputStreamSupplier(result) { file.inputStream() }
            return result
        }

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            val file = entries[uri.toString()]?.file ?: throw FileNotFoundException(uri.toString())
            file.parentFile?.mkdirs()
            val flags = if (mode.contains('w')) {
                ParcelFileDescriptor.MODE_CREATE or
                    ParcelFileDescriptor.MODE_TRUNCATE or
                    ParcelFileDescriptor.MODE_WRITE_ONLY
            } else {
                ParcelFileDescriptor.MODE_READ_ONLY
            }
            return ParcelFileDescriptor.open(file, flags)
        }

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor? {
            val entry = entries[uri.toString()] ?: return null
            val columns = projection?.toList() ?: listOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.RELATIVE_PATH,
                MediaStore.Images.Media.IS_PENDING,
                MediaStore.Images.Media.SIZE,
            )
            val cursor = MatrixCursor(columns.toTypedArray())
            cursor.addRow(columns.map { column ->
                when (column) {
                    MediaStore.Images.Media._ID -> uri.lastPathSegment?.toLongOrNull()
                    MediaStore.Images.Media.DISPLAY_NAME -> entry.values.getAsString(column)
                    MediaStore.Images.Media.MIME_TYPE -> entry.values.getAsString(column)
                    MediaStore.Images.Media.RELATIVE_PATH -> entry.values.getAsString(column)
                    MediaStore.Images.Media.IS_PENDING -> entry.values.getAsInteger(column) ?: 0
                    MediaStore.Images.Media.SIZE -> entry.file.length()
                    else -> null
                }
            }.toTypedArray<Any?>())
            return cursor
        }

        override fun getType(uri: Uri): String? =
            entries[uri.toString()]?.values?.getAsString(MediaStore.Images.Media.MIME_TYPE)

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
            val entry = entries.remove(uri.toString()) ?: return 0
            entry.file.delete()
            return 1
        }

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<out String>?,
        ): Int {
            val entry = entries[uri.toString()] ?: return 0
            values?.let(entry.values::putAll)
            return 1
        }

        fun clear() {
            entries.values.forEach { it.file.delete() }
            entries.clear()
            root.deleteRecursively()
        }
    }
}
