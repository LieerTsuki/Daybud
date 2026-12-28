package com.example.lifemanager.ui.diary

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifemanager.domain.diary.DiaryEntry
import com.example.lifemanager.domain.diary.DiaryMood
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercise Android's actual PDF writer and renderer without modifying any user records. */
@RunWith(AndroidJUnit4::class)
class DiaryPdfDeviceTest {
    @Test fun longMixedScriptDiaryRendersAcrossNonblankPages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("daybud-diary-", ".pdf", context.cacheDir)
        try {
            val date = LocalDate.of(2026, 10, 19)
            val entry = DiaryEntry(
                1, date, "秋游", "一路风景 · Mountains and rivers\n".repeat(180),
                DiaryMood.CALM, emptyList(), Instant.EPOCH, Instant.EPOCH, 1
            )
            file.outputStream().use { writeDiaryPdf(it, YearMonth.from(date), listOf(entry)) }
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
                assertTrue(pdf.pageCount > 1)
                repeat(pdf.pageCount) { index ->
                    pdf.openPage(index).use { page ->
                        val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                        try {
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            // Check the body area only, excluding the running header and footer.
                            val pixels = IntArray(500 * 710)
                            bitmap.getPixels(pixels, 0, 500, 42, 70, 500, 710)
                            assertTrue(pixels.any { it != Color.WHITE }, "Empty diary page $index")
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            }
        } finally {
            file.delete()
        }
    }
}
