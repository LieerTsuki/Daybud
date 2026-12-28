package com.example.lifemanager.ui.navigation

import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LifeReviewDeviceTest {
    @Test fun yearReportIsAReadableImageAndPdfWithoutEventNames() {
        val first = LocalDate.of(2024, 1, 1)
        val report = LifeReview(first, first.plusDays(365), mapOf(first to listOf("PRIVATE_EVENT_NAME")),
            mapOf("完成计划" to 1), listOf("¥3.00", "JPY 4"), ReviewPeriod.YEAR)
        val bytes = ByteArrayOutputStream().also { writeReviewGraphic(report, it, false) }.toByteArray()
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        try {
            assertEquals(720, bitmap.width)
            assertTrue(bitmap.height > bitmap.width)
        } finally { bitmap.recycle() }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("review-test-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { writeReviewGraphic(report, it, true) }
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
                assertEquals(1, pdf.pageCount)
                pdf.openPage(0).use { page -> assertEquals(720, page.width) }
            }
            val redacted = report.copy(days = mapOf(first to listOf("DIFFERENT_NAME")))
            val other = ByteArrayOutputStream().also { writeReviewGraphic(redacted, it, false) }.toByteArray()
            assertTrue(bytes.contentEquals(other))
        } finally { file.delete() }
    }
}
