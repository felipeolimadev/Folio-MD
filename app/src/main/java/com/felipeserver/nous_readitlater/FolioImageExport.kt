package com.felipeserver.nous_readitlater

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.felipeserver.nous_readitlater.sync.SyncMediaStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

internal data class FolioShareImage(
    val uri: Uri,
    val mimeType: String,
)

internal class FolioImageExport(context: Context) {
    private val appContext = context.applicationContext
    private val mediaStore = SyncMediaStore(appContext)

    internal suspend fun prepareShare(reference: String): FolioShareImage? = withContext(Dispatchers.IO) {
        val image = mediaStore.readImageForExport(reference) ?: return@withContext null
        val directory = File(appContext.cacheDir, "shared-images")
        if (!directory.exists() && !directory.mkdirs()) return@withContext null
        val file = File(directory, "folio-" + UUID.randomUUID() + "." + extensionForMime(image.mimeType))
        try {
            file.outputStream().buffered().use { it.write(image.bytes) }
            val uri = FileProvider.getUriForFile(
                appContext,
                appContext.packageName + ".fileprovider",
                file,
            )
            FolioShareImage(uri, image.mimeType)
        } catch (cancelled: CancellationException) {
            file.delete()
            throw cancelled
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    internal suspend fun saveToGallery(reference: String): Uri? = withContext(Dispatchers.IO) {
        val image = mediaStore.readImageForExport(reference) ?: return@withContext null
        val resolver = appContext.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "folio-" + System.currentTimeMillis() + "." + extensionForMime(image.mimeType))
            put(MediaStore.Images.Media.MIME_TYPE, image.mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Folio")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext null
        try {
            resolver.openOutputStream(uri, "w")?.use { it.write(image.bytes) }
                ?: throw IOException("Unable to open MediaStore output")
            val publish = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            if (resolver.update(uri, publish, null, null) <= 0) {
                throw IOException("Unable to publish MediaStore image")
            }
            uri
        } catch (cancelled: CancellationException) {
            resolver.delete(uri, null, null)
            throw cancelled
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
            null
        }
    }

    private fun extensionForMime(mimeType: String): String = when (mimeType.lowercase()) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        else -> "jpg"
    }
}
