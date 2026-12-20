package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object BitmapShareHelper {

    suspend fun saveAndSharePng(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String,
        chooserTitle: String = "Share MedXAliul AI Visual"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safePrefix = sanitizePrefix(fileNamePrefix)
            val outFile = File(exportsDir, "${safePrefix}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("Failed to encode PNG image.")
                }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
            }
        }
    }

    /**
     * Zero-permission Save to Gallery on Android 10+ (API 29+) using MediaStore IS_PENDING.
     * On API < 29, callers should launch ActivityResultContracts.CreateDocument("image/png")
     * and pass the resulting URI to [writePngToUri].
     */
    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                throw UnsupportedOperationException("Use document picker on Android 9 and below.")
            }
            val safePrefix = sanitizePrefix(fileNamePrefix)
            val displayName = "${safePrefix}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MedXAliul AI")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create MediaStore entry.")
            try {
                val stream = resolver.openOutputStream(itemUri)
                    ?: throw IOException("Could not open output stream for gallery image.")
                stream.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IOException("Failed to compress PNG image.")
                    }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(itemUri, doneValues, null, null)
                "Pictures/MedXAliul AI/$displayName"
            } catch (e: Exception) {
                resolver.delete(itemUri, null, null)
                throw e
            }
        }
    }

    suspend fun writePngToUri(
        context: Context,
        uri: Uri,
        bitmap: Bitmap
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Could not open destination file.")
            stream.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IOException("Failed to save PNG image.")
                }
            }
        }
    }

    private fun sanitizePrefix(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "medx_visual" }
}
