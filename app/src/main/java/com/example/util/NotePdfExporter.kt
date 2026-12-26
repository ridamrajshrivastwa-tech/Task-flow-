package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NotePdfExporter {

    suspend fun exportNoteToUri(
        context: Context,
        uri: Uri,
        title: String,
        category: String,
        body: String,
        updatedAtMillis: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            try {
                val pageWidth = 595 // A4 width in points
                val pageHeight = 842 // A4 height in points
                val margin = 48
                val contentWidth = pageWidth - margin * 2

                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 58, 138)
                    textSize = 22f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 11f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 12.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                val dividerPaint = Paint().apply {
                    color = Color.rgb(203, 213, 225)
                    strokeWidth = 1f
                }

                val safeTitle = title.ifBlank { "Untitled Note" }
                val cleanBody = NoteRichText.stripMarkdown(body).ifBlank { "(Empty note)" }
                val metaText = "$category  •  Updated ${TimeUtils.formatShortDateTime(updatedAtMillis)}  •  RR REMINDER"

                val bodyLayout = StaticLayout.Builder
                    .obtain(cleanBody, 0, cleanBody.length, bodyPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(4f, 1.18f)
                    .setIncludePad(false)
                    .build()

                var pageNumber = 1
                var startLine = 0
                val totalLines = bodyLayout.lineCount

                while (startLine < totalLines || pageNumber == 1) {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas = page.canvas

                    var y = margin.toFloat()
                    if (pageNumber == 1) {
                        val titleLayout = StaticLayout.Builder
                            .obtain(safeTitle, 0, safeTitle.length, titlePaint, contentWidth)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .build()
                        canvas.save()
                        canvas.translate(margin.toFloat(), y)
                        titleLayout.draw(canvas)
                        canvas.restore()
                        y += titleLayout.height + 10f

                        canvas.drawText(metaText, margin.toFloat(), y + metaPaint.textSize, metaPaint)
                        y += metaPaint.textSize + 14f
                        canvas.drawLine(margin.toFloat(), y, (pageWidth - margin).toFloat(), y, dividerPaint)
                        y += 18f
                    }

                    val availableHeight = (pageHeight - margin) - y
                    var currentLine = startLine
                    while (currentLine < totalLines) {
                        val lineTop = bodyLayout.getLineTop(currentLine)
                        val lineBottom = bodyLayout.getLineBottom(currentLine)
                        val firstTop = if (startLine < totalLines) bodyLayout.getLineTop(startLine) else 0
                        if (lineBottom - firstTop > availableHeight && currentLine > startLine) break
                        val lineStart = bodyLayout.getLineStart(currentLine)
                        val lineEnd = bodyLayout.getLineEnd(currentLine)
                        val lineStr = cleanBody.substring(lineStart, lineEnd).trimEnd('\n')
                        val drawY = y + (lineTop - firstTop) + bodyPaint.textSize
                        canvas.drawText(lineStr, margin.toFloat(), drawY, bodyPaint)
                        currentLine++
                    }

                    // Footer
                    val footerText = "Page $pageNumber"
                    canvas.drawText(footerText, (pageWidth - margin - metaPaint.measureText(footerText)), (pageHeight - 24).toFloat(), metaPaint)

                    pdf.finishPage(page)
                    if (currentLine >= totalLines) break
                    startLine = currentLine
                    pageNumber++
                }

                val out = context.contentResolver.openOutputStream(uri)
                    ?: error("Could not open selected PDF destination.")
                out.use { pdf.writeTo(it) }
            } finally {
                pdf.close()
            }
        }
    }
}
