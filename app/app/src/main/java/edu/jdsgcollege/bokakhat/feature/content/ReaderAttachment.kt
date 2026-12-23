package edu.jdsgcollege.bokakhat.feature.content

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import java.net.CookieHandler
import java.net.URI
import javax.net.ssl.HttpsURLConnection
import kotlin.math.max
import kotlin.math.roundToInt

private const val PREVIEW_EDGE = 1600
private const val MAX_ASPECT_RATIO = 32.0
internal data class RenderedSheet(val bitmap: Bitmap, val pageCount: Int)

/** The caller owns the private temporary file and deletes it, including on cancellation. */
internal suspend fun downloadReaderAttachment(target: File, attachment: CollegeAttachment): String {
    val validated = collegeAttachmentUrl(attachment.url) ?: throw IOException("Not a supported college attachment.")
    if (CookieHandler.getDefault() != null) throw IOException("Anonymous connection unavailable.")
    val context = currentCoroutineContext()
    val connection = URI(validated).toURL().openConnection() as HttpsURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 8_000
        connection.readTimeout = 10_000
        connection.useCaches = false
        connection.setRequestProperty("Accept", attachment.mime)
        connection.setRequestProperty("User-Agent", "JDSG-Student-Companion")
        if (connection.responseCode != 200) throw IOException("The attachment is unavailable.")
        if (connection.contentLengthLong > READER_FILE_LIMIT) throw IOException("This file is too large to preview.")
        return connection.inputStream.buffered().use { input ->
            input.mark(16)
            val header = ByteArray(12)
            var n = 0
            while (n < header.size) {
                val read = input.read(header, n, header.size - n)
                if (read < 0) break
                n += read
            }
            val mime = validatedReaderMime(header.copyOf(n), attachment.mime, connection.contentType)
            input.reset()
            target.outputStream().use { output -> copyReaderFile(input, output) { context.ensureActive() } }
            mime
        }
    } finally {
        connection.disconnect()
    }
}

internal fun renderReaderSheet(file: File, mime: String, pageIndex: Int): RenderedSheet {
    if (mime == "application/pdf") {
        val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        // The platform renderer takes ownership of fd only after successful construction.
        val renderer = try { PdfRenderer(fd) } catch (e: Exception) { fd.close(); throw e }
        return renderer.use { pdf ->
            if (pageIndex !in 0 until pdf.pageCount) throw IOException("The page couldn't be read.")
            pdf.openPage(pageIndex).use { page ->
                val width = page.width
                val height = page.height
                validateShape(width, height)
                val scale = PREVIEW_EDGE.toDouble() / max(width, height)
                val bitmap = Bitmap.createBitmap(
                    max(1, (width * scale).roundToInt()), max(1, (height * scale).roundToInt()), Bitmap.Config.ARGB_8888
                )
                bitmap.eraseColor(Color.WHITE)
                try {
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                } catch (e: Exception) {
                    bitmap.recycle()
                    throw e
                }
                RenderedSheet(bitmap, pdf.pageCount)
            }
        }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    validateShape(bounds.outWidth, bounds.outHeight)
    val options = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight).toLong() > PREVIEW_EDGE.toLong() * inSampleSize) inSampleSize *= 2
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return RenderedSheet(BitmapFactory.decodeFile(file.absolutePath, options) ?: throw IOException("The image is unavailable."), 1)
}

private fun validateShape(width: Int, height: Int) {
    if (width !in 1..32_768 || height !in 1..32_768 ||
        max(width, height).toDouble() / minOf(width, height) > MAX_ASPECT_RATIO
    ) throw IOException("This page is too large or has invalid dimensions.")
}
