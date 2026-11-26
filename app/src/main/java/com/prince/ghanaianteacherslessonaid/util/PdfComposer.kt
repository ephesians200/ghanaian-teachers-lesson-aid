package com.prince.ghanaianteacherslessonaid.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.ByteArrayOutputStream

/**
 * Tiny A4 document writer on android.graphics.pdf.PdfDocument: headings, wrapped paragraphs,
 * simple tables, and automatic page breaks. No external library needed, works fully offline.
 */
class PdfComposer(private val margin: Float = 40f) {
    private val pageWidth = 595
    private val pageHeight = 842
    private val doc = PdfDocument()
    private var page: PdfDocument.Page? = null
    private var canvas: Canvas? = null
    private var y = margin
    private var pageNumber = 0

    private val contentWidth get() = pageWidth - 2 * margin

    private fun paint(size: Float, bold: Boolean = false, color: Int = Color.BLACK) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    }

    init { startPage() }

    private fun startPage() {
        page?.let { doc.finishPage(it) }
        pageNumber++
        val p = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        page = p
        canvas = p.canvas
        y = margin
    }

    /** Starts a new page (e.g. one report card per page). */
    fun newPage() = startPage()

    private fun ensure(height: Float) {
        if (y + height > pageHeight - margin) startPage()
    }

    fun space(h: Float = 8f) { y += h }

    fun title(text: String, size: Float = 20f, center: Boolean = true) {
        val p = paint(size, bold = true)
        ensure(size + 10)
        val x = if (center) (pageWidth - p.measureText(text)) / 2f else margin
        canvas!!.drawText(text, x.coerceAtLeast(margin), y + size, p)
        y += size + 10
    }

    fun heading(text: String, size: Float = 13f) {
        val p = paint(size, bold = true, color = Color.rgb(27, 79, 216))
        ensure(size + 10)
        canvas!!.drawText(text, margin, y + size, p)
        y += size + 6
        line()
    }

    fun line() {
        val p = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }
        canvas!!.drawLine(margin, y, pageWidth - margin, y, p)
        y += 6
    }

    /** Wrapped paragraph. */
    fun paragraph(text: String, size: Float = 11f, bold: Boolean = false, indent: Float = 0f) {
        if (text.isBlank()) return
        val tp = paint(size, bold)
        val width = (contentWidth - indent).toInt().coerceAtLeast(50)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1f)
            .build()
        // Long paragraphs are split line by line so they can continue on the next page.
        var line = 0
        while (line < layout.lineCount) {
            val lineH = (layout.getLineBottom(line) - layout.getLineTop(line)).toFloat()
            ensure(lineH)
            val c = canvas!!
            c.save()
            c.translate(margin + indent, y - layout.getLineTop(line))
            c.clipRect(0f, layout.getLineTop(line).toFloat(), width.toFloat(), layout.getLineBottom(line).toFloat())
            layout.draw(c)
            c.restore()
            y += lineH
            line++
        }
        y += 4
    }

    /** "Label: value" on one line (value wraps if long). */
    fun field(label: String, value: String, size: Float = 11f) {
        paragraph("$label: ${value.ifBlank { "-" }}", size)
    }

    /** One table row; [widths] are fractions of the content width (should add up to 1). */
    fun row(cells: List<String>, widths: List<Float>, bold: Boolean = false, size: Float = 11f, shade: Boolean = false) {
        val tp = paint(size, bold)
        val height = size + 10
        ensure(height)
        val c = canvas!!
        if (shade) {
            c.drawRect(margin, y, pageWidth - margin, y + height, Paint().apply { color = Color.rgb(230, 236, 250) })
        }
        var x = margin
        cells.forEachIndexed { i, cell ->
            val w = contentWidth * widths[i]
            val shown = ellipsize(cell, tp, w - 8)
            c.drawText(shown, x + 4, y + size + 2, tp)
            x += w
        }
        y += height
        val gp = Paint().apply { color = Color.rgb(220, 220, 220); strokeWidth = 0.5f }
        c.drawLine(margin, y, pageWidth - margin, y, gp)
    }

    private fun ellipsize(text: String, p: TextPaint, width: Float): String {
        if (p.measureText(text) <= width) return text
        var end = text.length
        while (end > 1 && p.measureText(text.substring(0, end) + "...") > width) end--
        return text.substring(0, end) + "..."
    }

    /** Two signature lines side by side. */
    fun signatures(left: String, right: String) {
        ensure(50f)
        space(26f)
        val c = canvas!!
        val lp = Paint().apply { color = Color.BLACK; strokeWidth = 1f }
        val half = contentWidth / 2f
        c.drawLine(margin, y, margin + half - 20, y, lp)
        c.drawLine(margin + half + 20, y, pageWidth - margin, y, lp)
        val tp = paint(10f)
        c.drawText(left, margin, y + 14, tp)
        c.drawText(right, margin + half + 20, y + 14, tp)
        y += 24
    }

    /** Finishes the document and returns the PDF bytes. */
    fun finish(): ByteArray {
        page?.let { doc.finishPage(it) }
        page = null
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }
}
