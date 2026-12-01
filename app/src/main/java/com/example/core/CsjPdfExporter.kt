package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfExportResult(
    val file: File,
    val sizeBytes: Long,
    val withinCsj15MbLimit: Boolean
)

object CsjPdfExporter {
    const val CSJ_MAX_BYTES: Long = 15L * 1024L * 1024L

    fun exportLegalDocumentPdf(
        context: Context,
        title: String,
        subtitle: String,
        bodyParagraphs: List<String>,
        fileNamePrefix: String = "lexiapy_escrito"
    ): PdfExportResult {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outputFile = File(exportDir, "${fileNamePrefix}_${System.currentTimeMillis()}.pdf")

        val document = PdfDocument()
        val pageWidth = 595 // A4 width in points
        val pageHeight = 842 // A4 height in points
        val margin = 48f
        val maxLineWidth = pageWidth - margin * 2

        val headerPaint = Paint().apply {
            color = Color.rgb(15, 42, 71)
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(156, 114, 46)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(25, 32, 42)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val footerPaint = Paint().apply {
            color = Color.rgb(100, 110, 125)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            isAntiAlias = true
        }

        val timestamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PY")).format(Date())

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = 56f

        fun drawHeader() {
            canvas.drawText("LEXIAPARAGUAY · DOCUMENTO JURÍDICO (CSJ <= 15 MB)", margin, y, subPaint)
            y += 20f
            canvas.drawText(title.take(70), margin, y, headerPaint)
            y += 16f
            canvas.drawText(subtitle.take(90), margin, y, bodyPaint)
            y += 12f
            canvas.drawLine(margin, y, pageWidth - margin, y, subPaint)
            y += 20f
        }

        fun drawFooter(num: Int) {
            canvas.drawText(
                "Generado en www.lexiapy.com · $timestamp · Pág. $num · Apto Portal CSJ",
                margin,
                pageHeight - 28f,
                footerPaint
            )
        }

        drawHeader()

        for (paragraph in bodyParagraphs) {
            val words = paragraph.split(" ")
            val currentLine = StringBuilder()
            for (word in words) {
                val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (bodyPaint.measureText(candidate) > maxLineWidth) {
                    if (y > pageHeight - 54f) {
                        drawFooter(pageNumber)
                        document.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                        page = document.startPage(pageInfo)
                        canvas = page.canvas
                        y = 56f
                    }
                    canvas.drawText(currentLine.toString(), margin, y, bodyPaint)
                    y += 15f
                    currentLine.clear()
                    currentLine.append(word)
                } else {
                    currentLine.clear()
                    currentLine.append(candidate)
                }
            }
            if (currentLine.isNotEmpty()) {
                if (y > pageHeight - 54f) {
                    drawFooter(pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = 56f
                }
                canvas.drawText(currentLine.toString(), margin, y, bodyPaint)
                y += 15f
            }
            y += 8f
        }

        drawFooter(pageNumber)
        document.finishPage(page)

        FileOutputStream(outputFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()

        val sizeBytes = outputFile.length()
        return PdfExportResult(
            file = outputFile,
            sizeBytes = sizeBytes,
            withinCsj15MbLimit = sizeBytes <= CSJ_MAX_BYTES
        )
    }

    fun sharePdf(context: Context, file: File, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Compartir escrito jurídico PDF (CSJ)")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
