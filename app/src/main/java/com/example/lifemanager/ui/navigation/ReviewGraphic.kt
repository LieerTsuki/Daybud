package com.example.lifemanager.ui.navigation

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

// A single compact summary. No titles, diary content, service names or image attachments leave the app.
internal fun writeReviewGraphic(report: LifeReview, output: OutputStream, pdf: Boolean) {
    val rows = (report.dayCount + 13) / 14
    val height = 390 + rows * 27 + report.trend.size * 31 + report.paid.size * 32
    require(height <= 5400) { "汇总过长，请缩小时间范围" }
    fun render(canvas: Canvas) {
        val ink = Paint(Paint.ANTI_ALIAS_FLAG)
        val text = Color.rgb(27, 65, 56)
        val green = Color.rgb(27, 124, 94)
        val light = Color.rgb(217, 232, 216)
        fun line(value: String, y: Int, size: Int, x: Int = 40) {
            ink.color = text
            ink.textSize = size.toFloat()
            val width = ink.measureText(value)
            if (width > 680 - x) ink.textSize *= (680 - x) / width
            canvas.drawText(value, x.toFloat(), y.toFloat(), ink)
        }
        canvas.drawColor(Color.rgb(247, 249, 241))
        line("日子芽   /   ${report.period.label}回顾", 62, 34)
        line("${report.first}  —  ${report.last}", 107, 26)
        line(report.counts.entries.joinToString("     ") { "${it.key} ${it.value}" }, 163, 28)
        var y = 205
        report.paid.forEach { line("实付   $it", y, 23); y += 32 }
        line("有记录的日子   ${report.days.size} / ${report.dayCount}", y + 15, 26)
        y += 40
        val peak = report.days.values.maxOfOrNull { it.size } ?: 1
        repeat(report.dayCount) { i ->
            val count = report.days[report.first.plusDays(i.toLong())].orEmpty().size
            ink.color = if (count == 0) light else green
            if (count > 0) ink.alpha = 110 + (145f * count / peak).toInt()
            val left = 40f + (i % 14) * 46f
            val top = y + (i / 14) * 27f
            canvas.drawRoundRect(left, top, left + 40, top + 21, 5f, 5f, ink)
        }
        y += rows * 27 + 46
        line("记录趋势   /   ${if (report.period == ReviewPeriod.YEAR) "每月" else "每日"}条数", y, 26)
        val maximum = report.trend.maxOf { it.second }.coerceAtLeast(1)
        report.trend.forEach { (label, count) ->
            y += 31
            line(label, y, 20)
            ink.color = green
            canvas.drawRoundRect(119f, y - 16f, 119f + 456f * count / maximum, y.toFloat(), 5f, 5f, ink)
            line(count.toString(), y, 20, 595)
        }
        line("仅统计已记录的活动，金额按原币种汇总。", y + 58, 20)
    }
    if (pdf) {
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(720, height, 1).create())
            try { render(page.canvas) } finally { document.finishPage(page) }
            document.writeTo(output)
        } finally { document.close() }
    } else {
        val image = Bitmap.createBitmap(720, height, Bitmap.Config.ARGB_8888)
        try {
            render(Canvas(image))
            check(image.compress(Bitmap.CompressFormat.PNG, 100, output))
        } finally { image.recycle() }
    }
}
