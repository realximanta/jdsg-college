package edu.jdsgcollege.bokakhat.feature.notices

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

/** Public notices are available to guests. Never send account tokens, cookies, or student information. */
internal class PublicNoticeSource(
    private val apiBase: String,
    private val request: (String) -> String = ::readPublicJson,
    private val now: () -> Long = System::currentTimeMillis
) : NoticeSource {
    override fun fetch(): NoticeFeed {
        if (apiBase.isBlank()) return fromWebsite()
        val uri = URI(apiBase)
        require(uri.scheme == "https" && !uri.host.isNullOrEmpty() && uri.rawUserInfo == null &&
            uri.rawQuery == null && uri.rawFragment == null && uri.path.orEmpty().trim('/').isEmpty())
        val response = JSONObject(request(apiBase.trimEnd('/') + "/v1/notices"))
        val time = Instant.parse(response.getString("updatedAt")).toEpochMilli()
        require(time > 0 && time <= now() + 300_000)
        return NoticeFeed(rows(response.getJSONArray("notices"), worker = true), time, response.getBoolean("stale"))
    }

    private fun fromWebsite(): NoticeFeed {
        val root = "https://jdsgcollege.edu.in/wp-json/wp/v2"
        // Resolve the name rather than assuming a permanent numeric category or indexing every post.
        val categories = JSONArray(request("$root/categories?slug=notifications&_fields=id,slug"))
        val category = (0 until categories.length()).mapNotNull { categories.optJSONObject(it) }
            .singleOrNull { it.optString("slug") == "notifications" }?.optLong("id", 0)
            ?.takeIf { it > 0 } ?: throw IOException("Notification category unavailable")
        val url = "$root/posts?categories=$category&per_page=50&orderby=date&order=desc&_fields=id,title,link,date_gmt"
        return NoticeFeed(rows(JSONArray(request(url)), worker = false), now())
    }

    private fun rows(input: JSONArray, worker: Boolean): List<Notice> {
        val result = buildList {
            for (i in 0 until minOf(input.length(), 100)) {
                val raw = input.optJSONObject(i) ?: continue
                val id = raw.optString("id").toLongOrNull()?.takeIf { it > 0 }?.toString() ?: continue
                val url = officialNoticeUrl(raw.optString(if (worker) "url" else "link")) ?: continue
                val title = if (worker) raw.optString("title") else raw.optJSONObject("title")?.optString("rendered").orEmpty()
                val label = if (worker) title else plainWordPressTitle(title)
                val plain = label.replace(Regex("\\s+"), " ").trim().take(256)
                if (plain.isBlank()) continue
                val published = runCatching {
                    if (worker) Instant.parse(raw.getString("date"))
                    else LocalDateTime.parse(raw.getString("date_gmt").removeSuffix("Z")).toInstant(ZoneOffset.UTC)
                }.getOrNull()?.toString() ?: continue
                val category = raw.optString("category").takeIf { worker && it in setOf("Exams", "Admissions", "General") } ?: noticeCategory(plain)
                // Titles/links/dates only. Don't harvest or persist article bodies, attachments, or lists of people.
                add(Notice(id, plain, category, "Open the original notice on the college website.", url, published))
            }
        }.distinctBy { it.id }.sortedByDescending { Instant.parse(it.publishedAt) }
        if (input.length() != 0 && result.isEmpty()) throw IOException("No usable notice metadata")
        return result
    }
}

private fun readPublicJson(address: String): String {
    val connection = URI(address).toURL().openConnection() as HttpURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 8_000
        connection.readTimeout = 10_000
        connection.useCaches = false
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "JDSG-Student-Companion/3")
        if (connection.responseCode !in 200..299) throw IOException("Notice source unavailable")
        val limit = 512 * 1024
        if (connection.contentLengthLong > limit) throw IOException("Feed too large")
        val bytes = ByteArrayOutputStream()
        connection.inputStream.use { stream ->
            val chunk = ByteArray(8192)
            while (true) {
                val count = stream.read(chunk)
                if (count < 0) break
                if (bytes.size() + count > limit) throw IOException("Feed too large")
                bytes.write(chunk, 0, count)
            }
        }
        return bytes.toString(Charsets.UTF_8.name())
    } finally {
        connection.disconnect()
    }
}

// Titles are rendered as plain Compose text. Decode common WordPress escapes without loading HTML,
// images, article bodies, or a WebView. Keep unknown named entities verbatim.
private val titleEntities = mapOf("amp" to "&", "quot" to "\"", "apos" to "'", "lt" to "<", "gt" to ">",
    "nbsp" to " ", "ndash" to "–", "mdash" to "—", "lsquo" to "‘", "rsquo" to "’", "ldquo" to "“", "rdquo" to "”", "hellip" to "…")
private val titleEntityPattern = Regex("""&(#(?:[xX][0-9a-fA-F]+|[0-9]+)|[A-Za-z]+);""")
private fun plainWordPressTitle(raw: String): String = titleEntityPattern.replace(raw.take(3000).replace(Regex("<[^>]*>"), " ")) { match ->
    val name = match.groupValues[1]
    if (!name.startsWith("#")) titleEntities[name] ?: match.value
    else {
        val hex = name.startsWith("#x", ignoreCase = true)
        val cp = name.drop(if (hex) 2 else 1).toIntOrNull(if (hex) 16 else 10)
        if (cp != null && cp in 32..0x10ffff && cp !in 0xd800..0xdfff) String(Character.toChars(cp)) else ""
    }
}
