package edu.jdsgcollege.bokakhat.feature.content

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

class CollegeContentReaderTest {
    @get:Rule val compose = createComposeRule()
    private val articleUrl = "https://jdsgcollege.edu.in/?p=12345"

    @Test fun readerShowsFetchedBodyAndAttachmentAndRetriesWithoutBrowser() {
        val requests = AtomicInteger()
        compose.setContent {
            CollegeContentReader(articleUrl, "12345", "Saved title", "A saved listing excerpt") { _, _ ->
                if (requests.incrementAndGet() == 1) throw IOException("Test: offline")
                CollegeArticle("Fixture: publication", "2026-01-25T06:30:00Z", "Full text from our fixture.",
                    listOf(CollegeAttachment("Timetable", "https://jdsgcollege.edu.in/wp-content/uploads/schedule.pdf", "application/pdf")),
                    articleUrl)
            }
        }
        compose.waitUntil(5000) { compose.onAllNodesWithTag("reader-retry").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Preview only: A saved listing excerpt").assertExists()
        compose.onAllNodesWithTag("reader-body").assertCountEquals(0)
        compose.onNodeWithTag("reader-retry").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("reader-body").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("reader-title").assertTextContains("Fixture: publication")
        compose.onNodeWithTag("reader-body").assertTextContains("Full text from our fixture.")
        compose.onNodeWithTag("college-reader").performScrollToNode(hasTestTag("reader-attachment-0"))
        compose.onNodeWithTag("reader-attachment-0").assertTextContains("View PDF: Timetable").assertHasClickAction()
        assertEquals(2, requests.get())
    }

    @Test fun androidRendersBothPagesFromOneDocumentAndBoundsImageMemory() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val pdf = File.createTempFile("two-pages", ".pdf", cache)
        val png = File.createTempFile("sample", ".png", cache)
        try {
            val doc = PdfDocument()
            try {
                listOf(Color.RED, Color.BLUE).forEachIndexed { i, color ->
                    val info = PdfDocument.PageInfo.Builder(100, 120, i + 1).create()
                    val page = doc.startPage(info)
                    page.canvas.drawColor(color)
                    doc.finishPage(page)
                }
                pdf.outputStream().use(doc::writeTo)
            } finally { doc.close() }
            val first = renderReaderSheet(pdf, "application/pdf", 0)
            val next = renderReaderSheet(pdf, "application/pdf", 1)
            try {
                assertEquals(2, first.pageCount)
                assertEquals(Color.RED, first.bitmap.getPixel(10, 10))
                assertEquals(Color.BLUE, next.bitmap.getPixel(10, 10))
            } finally { first.bitmap.recycle(); next.bitmap.recycle() }
            val src = Bitmap.createBitmap(2000, 200, Bitmap.Config.ARGB_8888)
            try {
                src.eraseColor(Color.GREEN)
                png.outputStream().use { assertTrue(src.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            } finally { src.recycle() }
            val image = renderReaderSheet(png, "image/png", 0)
            try {
                assertEquals(1, image.pageCount)
                assertTrue(image.bitmap.width <= 1600)
                assertEquals(Color.GREEN, image.bitmap.getPixel(5,5))
            } finally { image.bitmap.recycle() }
        } finally { pdf.delete(); png.delete() }
    }
}
