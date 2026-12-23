package edu.jdsgcollege.bokakhat.feature.content

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale

internal const val READER_FILE_LIMIT = 12 * 1024 * 1024

/** Reject an error page masquerading as an attachment, including when a server omits its MIME. */
internal fun validatedReaderMime(header: ByteArray, expected: String, received: String?): String {
    fun prefix(vararg bytes: Int) = header.size >= bytes.size &&
        bytes.indices.all { (header[it].toInt() and 255) == bytes[it] }
    fun tag(s: String, offset: Int = 0) = header.size >= offset + s.length &&
        s.indices.all { header[it + offset].toInt() == s[it].code }
    val actual = when {
        tag("%PDF-") -> "application/pdf"
        prefix(137, 80, 78, 71, 13, 10, 26, 10) -> "image/png"
        prefix(255, 216, 255) -> "image/jpeg"
        tag("GIF87a") || tag("GIF89a") -> "image/gif"
        tag("RIFF") && tag("WEBP", 8) -> "image/webp"
        else -> throw IOException("This file isn't a supported PDF or image.")
    }
    fun normalized(value: String?) = when (val type = value?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)) {
        "image/jpg", "image/pjpeg" -> "image/jpeg"
        "application/x-pdf" -> "application/pdf"
        else -> type
    }
    if (actual != normalized(expected) ||
        normalized(received) !in setOf(null, "", "application/octet-stream", "binary/octet-stream", actual)
    ) throw IOException("The file type doesn't match this attachment.")
    return actual
}

/** Bound reads even when Content-Length is absent or unreliable. Never flush a partial excess block. */
internal fun copyReaderFile(input: InputStream, output: OutputStream, limit: Int = READER_FILE_LIMIT, checkActive: () -> Unit = {}) {
    val buffer = ByteArray(16 * 1024)
    var total = 0
    while (true) {
        checkActive()
        val count = input.read(buffer)
        if (count < 0) break
        if (count > limit - total) throw IOException("This file is too large to preview.")
        total += count
        output.write(buffer, 0, count)
    }
    if (total == 0) throw IOException("This file is empty.")
}


/** Attachment-only WP posts often have one line per link ("Download" or the filename).
 * Do not turn a multi-document campus index into an automatic download. */
internal fun shouldAutoPreviewReader(text: String, labels: List<String>, isNotice: Boolean, title: String): Boolean {
    if (labels.isEmpty() || (!isNotice && labels.size != 1)) return false
    fun norm(s: String) = s.trim().lowercase(Locale.ROOT).trimEnd('.', ':').replace(Regex("\\s+"), " ")
    val captions = labels.map(::norm).toSet() + norm(title)
    val actions = setOf("download", "download pdf", "download notice", "download attachment", "click here", "click here to download",
        "click here to download pdf", "click here to view", "view notice", "view pdf", "attachment", "pdf", "পিডিএফ", "ডাউনলোড", "ডাউনলোড কৰক")
    return text.lineSequence().map(::norm).filter { it.isNotBlank() }.all { it in captions || it in actions }
}
