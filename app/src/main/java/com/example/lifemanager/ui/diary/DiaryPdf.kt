package com.example.lifemanager.ui.diary

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.lifemanager.domain.diary.DiaryEntry
import java.io.OutputStream
import java.time.YearMonth

/** A4 points. Draw only whole lines, keeping Chinese and mixed-script wrapping from StaticLayout. */
internal fun writeDiaryPdf(output: OutputStream, month: YearMonth, entries: List<DiaryEntry>) {
    val pdf = PdfDocument()
    try {
        val ink = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f }
        val accent = TextPaint(ink).apply { color = 0xff276556.toInt() }
        var number = 0
        fun startPage(): PdfDocument.Page {
            val info = PdfDocument.PageInfo.Builder(595, 842, ++number).create()
            return pdf.startPage(info).also {
                it.canvas.drawText("Daybud    /    $month", 42f, 40f, accent)
                it.canvas.drawText("第 $number 页", 480f, 812f, accent)
                it.canvas.drawLine(42f, 50f, 553f, 50f, accent)
            }
        }
        var page = startPage()
        var y = 70
        fun nextPage() {
            pdf.finishPage(page)
            page = startPage()
            y = 70
        }
        fun paragraph(text: String, paint: TextPaint) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, 511)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(4f, 1f).build()
            var line = 0
            while (line < layout.lineCount) {
                val top = layout.getLineTop(line)
                if (y + layout.getLineBottom(line) - top > 786) nextPage()
                var last = line
                while (last + 1 < layout.lineCount && y + layout.getLineBottom(last + 1) - top <= 786) last++
                val height = layout.getLineBottom(last) - top
                page.canvas.apply {
                    save()
                    clipRect(42, y, 553, y + height)
                    translate(42f, (y - top).toFloat())
                    layout.draw(this)
                    restore()
                }
                y += height
                line = last + 1
            }
        }
        try {
            entries.forEach { entry ->
                if (y > 710) nextPage()
                paragraph(entry.date.toString() + (entry.mood?.let { "   ·   " + it.label } ?: ""), accent)
                paragraph(entry.title, TextPaint(ink).apply { textSize = 16f; isFakeBoldText = true })
                if (entry.body.isNotBlank()) paragraph(entry.body, ink)
                if (entry.media.isNotEmpty()) paragraph("另有 " + entry.media.size + " 个附件，仅在应用中查看", accent)
                y += 20
            }
        } finally {
            pdf.finishPage(page)
        }
        pdf.writeTo(output)
    } finally {
        pdf.close()
    }
}
