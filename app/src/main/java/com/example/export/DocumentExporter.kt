package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates real continuous A4 PDF files (595 x 842 pt) with MEDXALIUL footer,
 * scientific Unicode text, structured callouts/diagrams/formulas, and continuous page numbers,
 * plus valid OOXML .docx archives that open directly in Word / Google Docs / LibreOffice.
 */
object DocumentExporter {
    const val A4_WIDTH = 595
    const val A4_HEIGHT = 842
    private const val MARGIN_H = 42
    private const val MARGIN_TOP = 48
    private const val MARGIN_BOTTOM = 52
    private const val CONTENT_WIDTH = A4_WIDTH - MARGIN_H * 2

    fun splitIntoA4Pages(content: String): List<List<String>> {
        val pages = mutableListOf<List<String>>()
        var current = mutableListOf<String>()
        var charBudget = 0
        val maxCharsPerPage = 2300

        content.lines().forEach { rawLine ->
            val trimmed = rawLine.trimEnd()
            if (trimmed.trim() == "[PAGE_BREAK]") {
                if (current.isNotEmpty()) {
                    pages.add(current)
                    current = mutableListOf()
                    charBudget = 0
                }
                return@forEach
            }
            val weight = when {
                trimmed.startsWith("[DIAGRAM]") -> 320
                trimmed.startsWith("[TABLE]") -> 120
                trimmed.startsWith("# ") -> 160
                trimmed.startsWith("## ") -> 110
                else -> (trimmed.length + 40)
            }
            if (charBudget + weight > maxCharsPerPage && current.isNotEmpty()) {
                pages.add(current)
                current = mutableListOf()
                charBudget = 0
            }
            current.add(trimmed)
            charBudget += weight
        }
        if (current.isNotEmpty() || pages.isEmpty()) pages.add(current)
        return pages
    }

    suspend fun exportPdfToCache(
        context: Context,
        title: String,
        subject: String,
        content: String,
        accentHex: String = "#2563EB",
        handwrittenMode: Boolean = false
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "MedXAliul_Notes" }
            val outFile = File(exportDir, "${safeName}.pdf")
            FileOutputStream(outFile).use { stream ->
                writePdf(stream, title, subject, content, accentHex, handwrittenMode)
            }
            outFile
        }
    }

    suspend fun exportPdfToUri(
        context: Context,
        uri: Uri,
        title: String,
        subject: String,
        content: String,
        accentHex: String = "#2563EB",
        handwrittenMode: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                writePdf(stream, title, subject, content, accentHex, handwrittenMode)
            } ?: throw IllegalStateException("Unable to open destination file for PDF export.")
        }
    }

    private fun writePdf(
        outputStream: OutputStream,
        title: String,
        subject: String,
        content: String,
        accentHex: String,
        handwrittenMode: Boolean
    ) {
        val accentColor = try {
            Color.parseColor(accentHex)
        } catch (_: Exception) {
            Color.parseColor("#2563EB")
        }

        val pdf = PdfDocument()
        val bodyTypeface = if (handwrittenMode) {
            Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoTypeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        val boldTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

        val h1Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 17f
            typeface = boldTypeface
        }
        val h2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 13.5f
            typeface = boldTypeface
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#182033")
            textSize = 10.5f
            typeface = bodyTypeface
        }
        val formulaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = monoTypeface
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val boxBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val lineList = content.lines().filter { it.trim() != "[PAGE_BREAK]" }.ifEmpty { listOf(title) }
        val explicitBreaks = content.contains("[PAGE_BREAK]")
        val maxY = A4_HEIGHT - MARGIN_BOTTOM

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_TOP.toFloat()

        fun drawHeaderAndFooter(pgNum: Int, totalLabel: String) {
            boxBgPaint.color = accentColor
            canvas.drawRect(MARGIN_H.toFloat(), 26f, (A4_WIDTH - MARGIN_H).toFloat(), 28.5f, boxBgPaint)
            canvas.drawText("MEDXALIUL AI  •  $subject", MARGIN_H.toFloat(), 21f, metaPaint)
            canvas.drawText(title.take(36), A4_WIDTH - MARGIN_H - metaPaint.measureText(title.take(36)), 21f, metaPaint)

            boxBorderPaint.color = Color.parseColor("#CBD5E1")
            canvas.drawLine(MARGIN_H.toFloat(), (A4_HEIGHT - 34).toFloat(), (A4_WIDTH - MARGIN_H).toFloat(), (A4_HEIGHT - 34).toFloat(), boxBorderPaint)
            val footerLeft = "MEDXALIUL AI — Your Ultimate NEET Preparation Partner"
            val footerRight = "Page $pgNum $totalLabel"
            canvas.drawText(footerLeft, MARGIN_H.toFloat(), (A4_HEIGHT - 20).toFloat(), metaPaint)
            canvas.drawText(footerRight, A4_WIDTH - MARGIN_H - metaPaint.measureText(footerRight), (A4_HEIGHT - 20).toFloat(), metaPaint)
        }

        fun nextPage() {
            drawHeaderAndFooter(pageNumber, "")
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN_TOP.toFloat()
        }

        fun drawWrapped(text: String, paint: TextPaint, width: Int, x: Float, extraSpace: Float) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(80))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2.5f, 1.15f)
                .build()
            if (y + layout.height > maxY && y > MARGIN_TOP + 20f) {
                nextPage()
            }
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + extraSpace
        }

        val sections = if (explicitBreaks) content.split("[PAGE_BREAK]") else listOf(content)
        sections.forEachIndexed { secIdx, section ->
            if (secIdx > 0) nextPage()
            section.lines().forEach { raw ->
                val line = raw.trim()
                if (line.isEmpty()) {
                    y += 6f
                    return@forEach
                }
                when {
                    line.startsWith("# ") -> {
                        y += 4f
                        drawWrapped(line.removePrefix("# ").trim(), h1Paint, CONTENT_WIDTH, MARGIN_H.toFloat(), 8f)
                    }
                    line.startsWith("## ") -> {
                        y += 4f
                        drawWrapped(line.removePrefix("## ").trim(), h2Paint, CONTENT_WIDTH, MARGIN_H.toFloat(), 5f)
                    }
                    line.startsWith("### ") -> {
                        drawWrapped(line.removePrefix("### ").trim(), h2Paint, CONTENT_WIDTH, MARGIN_H.toFloat(), 4f)
                    }
                    line.startsWith("[FORMULA]") -> {
                        val txt = line.removePrefix("[FORMULA]").trim()
                        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, formulaPaint, CONTENT_WIDTH - 24).build()
                        val boxH = layout.height + 16f
                        if (y + boxH > maxY) nextPage()
                        val rect = RectF(MARGIN_H.toFloat(), y, (A4_WIDTH - MARGIN_H).toFloat(), y + boxH)
                        boxBgPaint.color = Color.parseColor("#EEF2FF")
                        boxBorderPaint.color = accentColor
                        canvas.drawRoundRect(rect, 6f, 6f, boxBgPaint)
                        canvas.drawRoundRect(rect, 6f, 6f, boxBorderPaint)
                        canvas.save()
                        canvas.translate((MARGIN_H + 12).toFloat(), y + 8f)
                        layout.draw(canvas)
                        canvas.restore()
                        y += boxH + 8f
                    }
                    line.startsWith("[DIAGRAM]") -> {
                        val txt = "DIAGRAM: " + line.removePrefix("[DIAGRAM]").trim()
                        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, bodyPaint, CONTENT_WIDTH - 24).build()
                        val boxH = layout.height + 28f
                        if (y + boxH > maxY) nextPage()
                        val rect = RectF(MARGIN_H.toFloat(), y, (A4_WIDTH - MARGIN_H).toFloat(), y + boxH)
                        boxBgPaint.color = Color.parseColor("#F1F5F9")
                        boxBorderPaint.color = Color.parseColor("#64748B")
                        canvas.drawRoundRect(rect, 6f, 6f, boxBgPaint)
                        canvas.drawRoundRect(rect, 6f, 6f, boxBorderPaint)
                        canvas.save()
                        canvas.translate((MARGIN_H + 12).toFloat(), y + 14f)
                        layout.draw(canvas)
                        canvas.restore()
                        y += boxH + 8f
                    }
                    line.startsWith("[CALLOUT]") -> {
                        val txt = line.removePrefix("[CALLOUT]").trim()
                        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, bodyPaint, CONTENT_WIDTH - 24).build()
                        val boxH = layout.height + 16f
                        if (y + boxH > maxY) nextPage()
                        val rect = RectF(MARGIN_H.toFloat(), y, (A4_WIDTH - MARGIN_H).toFloat(), y + boxH)
                        boxBgPaint.color = Color.parseColor("#F5F3FF")
                        canvas.drawRoundRect(rect, 6f, 6f, boxBgPaint)
                        boxBgPaint.color = accentColor
                        canvas.drawRect(MARGIN_H.toFloat(), y, (MARGIN_H + 4).toFloat(), y + boxH, boxBgPaint)
                        canvas.save()
                        canvas.translate((MARGIN_H + 12).toFloat(), y + 8f)
                        layout.draw(canvas)
                        canvas.restore()
                        y += boxH + 8f
                    }
                    line.startsWith("[FLAG]") -> {
                        val txt = "⚠ REVIEW REQUIRED: " + line.removePrefix("[FLAG]").trim()
                        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, bodyPaint, CONTENT_WIDTH - 24).build()
                        val boxH = layout.height + 14f
                        if (y + boxH > maxY) nextPage()
                        val rect = RectF(MARGIN_H.toFloat(), y, (A4_WIDTH - MARGIN_H).toFloat(), y + boxH)
                        boxBgPaint.color = Color.parseColor("#FEF3C7")
                        boxBorderPaint.color = Color.parseColor("#D97706")
                        canvas.drawRoundRect(rect, 6f, 6f, boxBgPaint)
                        canvas.drawRoundRect(rect, 6f, 6f, boxBorderPaint)
                        canvas.save()
                        canvas.translate((MARGIN_H + 12).toFloat(), y + 7f)
                        layout.draw(canvas)
                        canvas.restore()
                        y += boxH + 8f
                    }
                    line.startsWith("[TABLE]") -> {
                        val cols = line.removePrefix("[TABLE]").split("|").map { it.trim() }.filter { it.isNotEmpty() }
                        val rowText = cols.joinToString("   |   ")
                        drawWrapped(rowText, formulaPaint, CONTENT_WIDTH - 12, (MARGIN_H + 6).toFloat(), 4f)
                    }
                    else -> {
                        drawWrapped(line, bodyPaint, CONTENT_WIDTH, MARGIN_H.toFloat(), 3.5f)
                    }
                }
            }
        }
        drawHeaderAndFooter(pageNumber, "(Final)")
        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
    }

    suspend fun exportDocxToCache(
        context: Context,
        title: String,
        subject: String,
        content: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "MedXAliul_Notes" }
            val outFile = File(exportDir, "${safeName}.docx")
            FileOutputStream(outFile).use { stream -> writeDocx(stream, title, subject, content) }
            outFile
        }
    }

    suspend fun exportDocxToUri(
        context: Context,
        uri: Uri,
        title: String,
        subject: String,
        content: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                writeDocx(stream, title, subject, content)
            } ?: throw IllegalStateException("Unable to open destination file for DOCX export.")
        }
    }

    private fun writeDocx(outputStream: OutputStream, title: String, subject: String, content: String) {
        fun esc(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        val bodyXml = buildString {
            append(docxParagraph("MEDXALIUL AI • $subject", bold = true, sizeHalfPts = 20, color = "2563EB"))
            append(docxParagraph(title, bold = true, sizeHalfPts = 32, color = "0F172A"))
            content.lines().forEach { raw ->
                val line = raw.trim()
                when {
                    line == "[PAGE_BREAK]" -> append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>")
                    line.startsWith("# ") -> append(docxParagraph(line.removePrefix("# "), bold = true, sizeHalfPts = 28, color = "1D4ED8"))
                    line.startsWith("## ") -> append(docxParagraph(line.removePrefix("## "), bold = true, sizeHalfPts = 24, color = "312E81"))
                    line.startsWith("### ") -> append(docxParagraph(line.removePrefix("### "), bold = true, sizeHalfPts = 22, color = "4338CA"))
                    line.startsWith("[FORMULA]") -> append(docxParagraph("Formula: ${line.removePrefix("[FORMULA]").trim()}", bold = true, sizeHalfPts = 21, color = "0F172A", font = "Courier New"))
                    line.startsWith("[DIAGRAM]") -> append(docxParagraph("Diagram: ${line.removePrefix("[DIAGRAM]").trim()}", italic = true, sizeHalfPts = 20, color = "334155"))
                    line.startsWith("[CALLOUT]") -> append(docxParagraph("High-Yield: ${line.removePrefix("[CALLOUT]").trim()}", bold = true, sizeHalfPts = 20, color = "6D28D9"))
                    line.startsWith("[FLAG]") -> append(docxParagraph("REVIEW REQUIRED: ${line.removePrefix("[FLAG]").trim()}", bold = true, sizeHalfPts = 20, color = "B45309"))
                    line.startsWith("[TABLE]") -> append(docxParagraph(line.removePrefix("[TABLE]").replace("|", "  |  "), sizeHalfPts = 20, color = "0F172A", font = "Courier New"))
                    line.isEmpty() -> append("<w:p/>")
                    else -> append(docxParagraph(line, sizeHalfPts = 21, color = "1E293B"))
                }
            }
            append(docxParagraph("MEDXALIUL AI — Your Ultimate NEET Preparation Partner", italic = true, sizeHalfPts = 18, color = "64748B"))
            // A4 page size in twips: 11906 x 16838 (210mm x 297mm)
            append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1000\" w:right=\"1000\" w:bottom=\"1000\" w:left=\"1000\"/></w:sectPr>")
        }

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$bodyXml</w:body></w:document>"""

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

        val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        ZipOutputStream(outputStream).use { zos ->
            fun addEntry(name: String, body: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(body.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypesXml)
            addEntry("_rels/.rels", relsXml)
            addEntry("word/document.xml", documentXml.replace("&(?!(amp|lt|gt|quot);)".toRegex(), "&amp;"))
        }
    }

    private fun docxParagraph(
        text: String,
        bold: Boolean = false,
        italic: Boolean = false,
        sizeHalfPts: Int = 21,
        color: String = "1E293B",
        font: String = "Calibri"
    ): String {
        val escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        val bTag = if (bold) "<w:b/>" else ""
        val iTag = if (italic) "<w:i/>" else ""
        return "<w:p><w:r><w:rPr><w:rFonts w:ascii=\"$font\" w:hAnsi=\"$font\"/>$bTag$iTag" +
            "<w:color w:val=\"$color\"/><w:sz w:val=\"$sizeHalfPts\"/></w:rPr>" +
            "<w:t xml:space=\"preserve\">$escaped</w:t></w:r></w:p>"
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }
}
