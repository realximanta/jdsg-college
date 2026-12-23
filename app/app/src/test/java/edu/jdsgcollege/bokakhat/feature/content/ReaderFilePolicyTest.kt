package edu.jdsgcollege.bokakhat.feature.content

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException

class ReaderFilePolicyTest {
    @Test fun requiresMatchingMagicEvenWhenMimeLooksRight() {
        val signature = "%PDF-1.7".toByteArray()
        assertEquals("application/pdf", validatedReaderMime(signature, "application/pdf", "application/octet-stream"))
        assertThrows(IOException::class.java) { validatedReaderMime("<html>".toByteArray(), "application/pdf", "application/pdf") }
        assertThrows(IOException::class.java) { validatedReaderMime(signature, "image/png", "image/png") }
        assertThrows(IOException::class.java) { validatedReaderMime(signature, "application/pdf", "text/html") }
    }

    @Test fun autoPreviewDoesNotMistakeLinkLabelsForAnArticleOrDownloadAListing() {
        assertTrue(shouldAutoPreviewReader("Download", listOf("Routine.pdf"), true, "Routine"))
        assertTrue(shouldAutoPreviewReader("Routine.pdf", listOf("Routine.pdf"), true, "Routine"))
        assertTrue(shouldAutoPreviewReader("", listOf("Circular"), true, "Routine"))
        assertFalse(shouldAutoPreviewReader("Please bring your ID for admission.", listOf("Application"), true, "Admission"))
        assertFalse(shouldAutoPreviewReader("2025.pdf\n2026.pdf", listOf("2025.pdf", "2026.pdf"), false, "Calendars"))
        assertFalse(shouldAutoPreviewReader("", emptyList(), true, "Empty"))
    }

    @Test fun pngAndWebpHeadersAreRecognised() {
        val png = byteArrayOf(137.toByte(), 80, 78, 71, 13, 10, 26, 10)
        assertEquals("image/png", validatedReaderMime(png, "image/png", "image/png; charset=binary"))
        assertEquals("image/webp", validatedReaderMime("RIFF0123WEBP".toByteArray(), "image/webp", null))
        assertThrows(IOException::class.java) { validatedReaderMime("RIFF0123WAVE".toByteArray(), "image/webp", null) }
    }

    @Test fun streamLimitIsInclusiveAndCannotBeBypassedWithoutContentLength() {
        val out = ByteArrayOutputStream()
        copyReaderFile("abcd".byteInputStream(), out, 4)
        assertArrayEquals("abcd".toByteArray(), out.toByteArray())
        assertThrows(IOException::class.java) { copyReaderFile("abcde".byteInputStream(), ByteArrayOutputStream(), 4) }
        assertThrows(IOException::class.java) { copyReaderFile("".byteInputStream(), ByteArrayOutputStream(), 4) }
    }
}
