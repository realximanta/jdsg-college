package edu.jdsgcollege.bokakhat.feature.content

import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.select.NodeTraversor
import org.jsoup.select.NodeVisitor
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.CookieHandler
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.util.Locale

internal data class CollegeArticle(val title: String, val publishedAt: String, val text: String, val attachments: List<CollegeAttachment>, val sourceUrl: String)
internal data class CollegeAttachment(val label: String, val url: String, val mime: String)

private val collegeHosts = setOf("jdsgcollege.edu.in", "www.jdsgcollege.edu.in")
private const val payloadLimit = 2 * 1024 * 1024
private val mediaTypes = mapOf("pdf" to "application/pdf", "png" to "image/png", "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "webp" to "image/webp", "gif" to "image/gif")
private fun official(value: String): URI? = runCatching {
    if (value.length !in 1..4096 || value.any { it.isISOControl() || it == '\\' }) return null
    val uri = URI(value)
    if (!uri.scheme.equals("https", true) || uri.host?.lowercase(Locale.ROOT) !in collegeHosts ||
        uri.rawUserInfo != null || uri.port !in setOf(-1,443) || uri.path.orEmpty().any { it.isISOControl() || it == '\\' } ||
        uri.path.orEmpty().split('/').any { it == "." || it == ".." }) return null
    URI(uri.toASCIIString().substringBefore('#'))
}.getOrNull()

private fun mime(uri: URI): String? = mediaTypes[uri.path.orEmpty().substringAfterLast('.', "").lowercase(Locale.ROOT)]
internal fun collegeAttachmentUrl(value: String): String? =
    official(value)?.takeIf { it.path.startsWith("/wp-content/uploads/") && mime(it) != null }?.toASCIIString()

private fun publicPage(value: String): URI? = official(value)?.takeIf { uri ->
    val path = uri.path.orEmpty()
    val simpleQuery = uri.rawQuery?.matches(Regex("(?:p|page_id)=[1-9][0-9]{0,11}")) == true
    if (path.isBlank() || path == "/") simpleQuery
    else uri.rawQuery == null && path.length <= 2048 && path.trim('/').split('/').all {
        it.isNotBlank() && it.all { c -> c.isLetterOrDigit() || c in "-_" || Character.getType(c) in 6..8 }
    } && !path.startsWith("/wp-")
}

/** Public, uncredentialed, user-selected reading only. Does not mirror notices in the background. */
internal class CollegeContentSource(private val request: (String, String) -> String = ::readPublic) {
    fun fetch(sourceUrl: String, postId: String? = null): CollegeArticle {
        val page = publicPage(sourceUrl) ?: throw IOException("Unsupported college page")
        val id = postId?.takeIf { it.matches(Regex("[1-9][0-9]{0,11}")) }
        val url = page.toASCIIString()
        val root = "https://jdsgcollege.edu.in/wp-json/wp/v2"
        val fields = "_fields=id,link,date_gmt,title,content"
        val slug = URLEncoder.encode(page.path.trimEnd('/').substringAfterLast('/'), "UTF-8")
        val endpoint = when {
            id != null -> "$root/posts/$id?$fields"
            page.rawQuery?.startsWith("p=") == true -> "$root/posts/${page.rawQuery.substringAfter('=')}?$fields"
            page.rawQuery?.startsWith("page_id=") == true -> "$root/pages/${page.rawQuery.substringAfter('=')}?$fields"
            else -> "$root/pages?slug=$slug&$fields&per_page=50"
        }
        // A WAF, empty builder shortcode, or inaccessible REST endpoint must not force a WebView.
        try {
            val raw = request(endpoint, "application/json")
            val entries = if (raw.trimStart().startsWith("[")) JSONArray(raw) else JSONArray().put(JSONObject(raw))
            for (i in 0 until minOf(entries.length(), 50)) {
                val item = entries.optJSONObject(i) ?: continue
                val canonical = publicPage(item.optString("link")) ?: continue
                val exact = if (page.rawQuery != null)
                    page.rawQuery.substringAfter('=') == item.optLong("id", 0).toString()
                else canonical.path.trimEnd('/') == page.path.trimEnd('/')
                if (!exact || (id != null && item.optLong("id", 0).toString() != id)) continue
                val content = item.optJSONObject("content") ?: continue
                if (content.optBoolean("protected", false)) continue
                val html = content.optString("rendered").takeIf { it.isNotBlank() && !it.contains("[vc_") } ?: continue
                val title = Jsoup.parseBodyFragment(item.optJSONObject("title")?.optString("rendered").orEmpty()).text()
                val fragment = Jsoup.parseBodyFragment(html, url).body()
                return article(title, item.optString("date_gmt").removeSuffix("Z").let { if (it.isBlank()) "" else it + "Z" }, fragment, url)
            }
        } catch (_: IOException) {
            // Try the canonical public page once.
        } catch (_: org.json.JSONException) {
            // Some hosts return the HTML challenge page even for application/json requests.
        }
        return htmlArticle(request(url, "text/html"), url)
    }
}

/** Connection does not use account transport, send credentials, execute code, or follow redirects. */
private fun readPublic(address: String, accept: String): String {
    val uri = official(address) ?: throw IOException("Invalid public source")
    if (CookieHandler.getDefault() != null) throw IOException("Anonymous connection unavailable")
    val connection = uri.toURL().openConnection() as HttpURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        connection.connectTimeout = 4000
        connection.readTimeout = 6000
        connection.setRequestProperty("Accept", accept)
        connection.setRequestProperty("User-Agent", "JDSG-Student-Companion/3.1")
        if (connection.responseCode !in 200..299 || connection.contentLengthLong > payloadLimit) throw IOException("Source is unavailable")
        val bytes = ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val block = ByteArray(8192)
            while (true) {
                val n = input.read(block)
                if (n < 0) break
                if (bytes.size() + n > payloadLimit) throw IOException("Page exceeds reader limit")
                bytes.write(block, 0, n)
            }
        }
        return bytes.toString(Charsets.UTF_8.name())
    } finally { connection.disconnect() }
}

internal fun htmlArticle(html: String, url: String): CollegeArticle {
    if (publicPage(url) == null || html.length > payloadLimit) throw IOException("Unsupported page")
    val doc = Jsoup.parse(html, url)
    val root = listOf("main .entry-content", "article .entry-content", "[itemprop=articleBody]", ".entry-content", ".the_content_wrapper", "main article")
        .firstNotNullOfOrNull { doc.selectFirst(it) } ?: throw IOException("No article on page")
    val title = listOf("h1.entry-title", "h1.title", "article h1", "main h1", "main h2")
        .firstNotNullOfOrNull { doc.selectFirst(it)?.text()?.takeIf(String::isNotBlank) }
        ?: doc.title().substringBefore(" – ").substringBefore(" | ")
    val date = doc.selectFirst("meta[property=article:published_time]")?.attr("content")
        ?: doc.selectFirst("article time[datetime], time.published[datetime]")?.attr("datetime").orEmpty()
    // Some themes place the actual post's featured figure outside the article body.
    if (!root.select("img").any()) {
        doc.selectFirst(".single-photo-wrapper img, figure.wp-block-post-featured-image img")?.clone()?.let { root.appendChild(it) }
    }
    return article(title, date, root, url)
}

private fun article(title: String, date: String, root: Element, url: String): CollegeArticle {
    val base = URI(url)
    root.select("script,style,form,noscript,template,nav,header,footer,aside,svg,canvas,button,textarea,[hidden],[aria-hidden=true],.sharedaddy,.post-nav,.comments-area").remove()
    val attachments = LinkedHashMap<String, CollegeAttachment>()
    for (el in root.select("a[href],img,object[data],embed[src],iframe[src]")) {
        val values = when (el.normalName()) {
            "a" -> listOf(el.attr("href"))
            "img" -> listOf(el.attr("data-src"), el.attr("data-lazy-src"), el.attr("src"))
            "object" -> listOf(el.attr("data"))
            else -> listOf(el.attr("src"))
        }
        val safe = values.firstNotNullOfOrNull { s ->
            s.trim().takeIf { it.isNotEmpty() && it.length <= 4096 && !it.startsWith("#") }?.let {
                runCatching { collegeAttachmentUrl(base.resolve(it).toASCIIString()) }.getOrNull()
            }
        } ?: continue
        // If an image links to its full-size counterpart or to a PDF, show the linked file, not a second thumbnail.
        if (el.normalName() == "img") {
            val link = el.closest("a[href]")?.attr("href")
            if (link != null && runCatching { collegeAttachmentUrl(base.resolve(link).toASCIIString()) }.getOrNull() != null) continue
        }
        val uri = URI(safe)
        val label = (if (el.normalName() == "a") el.text().ifBlank { el.attr("title") } else el.attr("alt").ifBlank { el.attr("title") })
            .ifBlank { uri.path.substringAfterLast('/') }.take(240)
        if (attachments.size >= 120 && safe !in attachments) throw IOException("Too many attachments for this reader")
        attachments.putIfAbsent(safe, CollegeAttachment(label, safe, requireNotNull(mime(uri))))
    }
    root.select("iframe,object,embed").remove()
    val text = nativeText(root)
    if (title.isBlank() || (attachments.isEmpty() && (text.isBlank() || text.equals(title, true)))) throw IOException("No readable article content")
    return CollegeArticle(title.trim().take(500), date.take(64), text, attachments.values.toList(), url)
}

private val spaced = Regex("\\s+")
private val blockTags = setOf("p","div","section","li","ul","ol","figure","figcaption","blockquote","h1","h2","h3","h4","h5","h6","tr","table","dl","dt","dd","pre")
private fun nativeText(root: Element): String {
    val out = StringBuilder()
    fun line() { if (out.isNotEmpty() && out.last() != '\n') out.append('\n') }
    NodeTraversor.traverse(object : NodeVisitor {
        override fun head(node: Node, depth: Int) {
            if (node is TextNode) out.append(spaced.replace(node.wholeText, " "))
            if (node is Element) when (node.normalName()) {
                "br" -> line()
                "li" -> { line(); out.append("• ") }
                in blockTags -> line()
            }
        }
        override fun tail(node: Node, depth: Int) {
            if (node is Element) when (node.normalName()) {
                "td","th" -> if (node.nextElementSibling() != null) out.append(" | ")
                in blockTags -> line()
            }
        }
    }, root)
    return out.lineSequence().map { it.trim().replace(Regex(" {2,}"), " ") }.filter(String::isNotBlank).joinToString("\n")
}
