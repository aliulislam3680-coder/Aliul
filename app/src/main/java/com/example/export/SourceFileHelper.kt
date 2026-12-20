package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.UploadedSourceFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlin.math.min

object SourceFileHelper {
    const val MAX_SINGLE_FILE_BYTES = 15L * 1024L * 1024L // 15 MB
    const val MAX_TOTAL_BYTES = 18L * 1024L * 1024L // Keep inline payloads under 20 MB

    val allowedMimeTypes = setOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "text/plain",
        "image/png",
        "image/jpeg",
        "image/webp"
    )

    suspend fun inspectUri(context: Context, uri: Uri): Result<UploadedSourceFile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                var name = "document"
                var size = 0L
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                        }
                    }

                val mime = resolver.getType(uri) ?: inferMime(name)
                require(mime in allowedMimeTypes || mime.startsWith("image/")) {
                    "Unsupported file type: $mime. Please select PDF, DOCX, PPTX, TXT, or an image."
                }
                if (size > MAX_SINGLE_FILE_BYTES) {
                    throw IllegalArgumentException(
                        "$name exceeds the 15 MB per-file safety limit (${formatSize(size)})."
                    )
                }

                val pageCount = if (mime == "application/pdf") {
                    countPdfPages(context, uri)
                } else 1

                val preview = when {
                    mime == "text/plain" -> readTextPreview(context, uri).take(3000)
                    mime.endsWith("wordprocessingml.document") -> extractDocxText(context, uri).take(3000)
                    mime.endsWith("presentationml.presentation") -> extractPptxText(context, uri).take(3000)
                    mime == "application/pdf" -> "PDF document • $pageCount page(s) • ${formatSize(size)}"
                    else -> "Image file • ${formatSize(size)}"
                }

                UploadedSourceFile(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    mimeType = mime,
                    sizeBytes = size,
                    uriString = uri.toString(),
                    pageCount = pageCount,
                    extractedPreview = preview
                )
            }
        }

    suspend fun loadBitmapScaled(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1400
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > maxDimension) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun renderPdfPages(
        context: Context,
        uri: Uri,
        maxPages: Int = 8,
        maxWidth: Int = 1240
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val result = mutableListOf<Bitmap>()
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext emptyList()
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = min(renderer.pageCount, maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val scale = maxWidth.toFloat() / page.width.coerceAtLeast(1)
                        val w = (page.width * scale).toInt().coerceAtLeast(1)
                        val h = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(bmp)
                    }
                }
            }
        }
        result
    }

    suspend fun readBytesBounded(context: Context, uri: Uri, maxBytes: Long = MAX_SINGLE_FILE_BYTES): ByteArray? =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) return@use null
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun readFullText(context: Context, file: UploadedSourceFile): String =
        withContext(Dispatchers.IO) {
            val uri = Uri.parse(file.uriString)
            when {
                file.mimeType == "text/plain" -> readTextPreview(context, uri)
                file.mimeType.endsWith("wordprocessingml.document") -> extractDocxText(context, uri)
                file.mimeType.endsWith("presentationml.presentation") -> extractPptxText(context, uri)
                else -> ""
            }
        }

    private fun countPdfPages(context: Context, uri: Uri): Int = try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        } ?: 1
    } catch (_: Exception) {
        1
    }

    private fun readTextPreview(context: Context, uri: Uri): String = try {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
            it.readText().take(35000)
        }.orEmpty()
    } catch (_: Exception) {
        ""
    }

    private fun extractDocxText(context: Context, uri: Uri): String =
        extractXmlTextFromZip(context, uri) { name -> name == "word/document.xml" }

    private fun extractPptxText(context: Context, uri: Uri): String =
        extractXmlTextFromZip(context, uri) { name ->
            name.startsWith("ppt/slides/slide") && name.endsWith(".xml")
        }

    private fun extractXmlTextFromZip(
        context: Context,
        uri: Uri,
        entryFilter: (String) -> Boolean
    ): String {
        val sb = StringBuilder()
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entryFilter(entry.name)) {
                            val xml = zis.bufferedReader().readText()
                            val clean = xml
                                .replace(Regex("</w:p>|</a:p>"), "\n")
                                .replace(Regex("<[^>]+>"), " ")
                                .replace("&amp;", "&")
                                .replace("&lt;", "<")
                                .replace("&gt;", ">")
                                .replace("&quot;", "\"")
                                .replace(Regex("[ \t]+"), " ")
                                .trim()
                            if (clean.isNotEmpty()) {
                                sb.append(clean).append("\n\n")
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
            }
        } catch (_: Exception) {
            return ""
        }
        return sb.toString().take(35000)
    }

    private fun inferMime(name: String): String = when {
        name.endsWith(".pdf", true) -> "application/pdf"
        name.endsWith(".docx", true) -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        name.endsWith(".pptx", true) -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        name.endsWith(".txt", true) -> "text/plain"
        name.endsWith(".png", true) -> "image/png"
        name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) -> "image/jpeg"
        name.endsWith(".webp", true) -> "image/webp"
        else -> "application/octet-stream"
    }

    fun formatSize(bytes: Long): String = when {
        bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }
}
