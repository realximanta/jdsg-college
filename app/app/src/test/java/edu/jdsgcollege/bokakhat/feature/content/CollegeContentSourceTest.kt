package edu.jdsgcollege.bokakhat.feature.content

import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class CollegeContentSourceTest {
    private val page = "https://jdsgcollege.edu.in/academic-calendar-2/"
    private fun article(body: String) = "<html><head><title>Academic Calendar | College</title></head><body><nav>Site menu</nav><main><h1>Academic Calendar</h1><div class='entry-content'>$body</div></main></body></html>"

    @Test fun keepsArticleParagraphsListsAndTableRowsNotMenuOrScripts() {
        val item = htmlArticle(article("<p>First &amp; second.</p><ul><li>First point</li><li>Second point</li></ul><table><tr><th>Subject Name</th><th>Seat Major</th><th>Seat Minor</th></tr><tr><td>History</td><td>40</td><td>50</td></tr></table><script>alert(1)</script><nav>Wrong section</nav>"),page)
        assertEquals("Academic Calendar", item.title)
        assertEquals("First & second.\n• First point\n• Second point\nSubject Name | Seat Major | Seat Minor\nHistory | 40 | 50",item.text)
    }

    @Test fun showsOnlyPublishedImagesAndPdfsAndDeduplicatesThumbnail() {
        val item = htmlArticle(article("<base href='https://other.invalid/'><a href='/wp-content/uploads/2026/calendar.pdf'>Calendar</a><a href='/wp-content/uploads/2026/calendar.pdf'><img src='/wp-content/uploads/2026/thumb.jpg'></a><p><img data-src='/wp-content/uploads/2026/notice.jpg' alt='Notice scan'></p><a href='https://other.invalid/a.pdf'>External</a><img src='data:image/jpeg;base64,z'>"),page)
        assertEquals(listOf("application/pdf","image/jpeg"), item.attachments.map { it.mime })
        assertEquals(listOf("Calendar","Notice scan"), item.attachments.map { it.label })
        assertEquals("https://jdsgcollege.edu.in/wp-content/uploads/2026/notice.jpg",item.attachments.last().url)
    }

    @Test fun mediaOnlyNoticeHasActualDocumentAndNoMadeUpSummary() {
        val item = htmlArticle(article("<figure><img src='/wp-content/uploads/2026/scan.jpg'></figure>"),page)
        assertEquals("",item.text)
        assertEquals("scan.jpg",item.attachments.single().label)
        val embedded = htmlArticle(article("<iframe src='/wp-content/uploads/2026/calendar.pdf'>Fallback text</iframe>"),page)
        assertEquals("",embedded.text)
        assertEquals("application/pdf",embedded.attachments.single().mime)
    }

    @Test fun shellOrUnsupportedContentIsNotMisrepresentedAsAnArticle() {
        for (html in listOf("<html><title>Forbidden</title><nav>Home</nav></html>",article("<script>private</script><img src='https://outside.invalid/img.jpg'>"),article("<h1>Academic Calendar</h1>"))) {
            assertThrows(IOException::class.java) { htmlArticle(html,page) }
        }
    }

    @Test fun rejectsUnsafeAttachmentUrlsBeforeDownload() {
        val valid = "https://jdsgcollege.edu.in/wp-content/uploads/2026/scan.pdf"
        assertEquals(valid,collegeAttachmentUrl("$valid#page=2"))
        listOf("http://jdsgcollege.edu.in/wp-content/uploads/a.png","https://jdsgcollege.edu.in.evil.test/wp-content/uploads/a.pdf","https://a@jdsgcollege.edu.in/wp-content/uploads/a.pdf","https://jdsgcollege.edu.in:8443/wp-content/uploads/a.pdf","https://jdsgcollege.edu.in/wp-content/uploads/../a.pdf","https://jdsgcollege.edu.in/wp-content/uploads/%2e%2e/a.pdf","https://jdsgcollege.edu.in/wp-admin/a.pdf","https://jdsgcollege.edu.in/wp-content/uploads/f.html","data:text/plain,hi","javascript:alert(1)").forEach { assertNull(it,collegeAttachmentUrl(it)) }
    }

    @Test fun unknownPostIdAndBlockedRestFallBackOnlyToExactOriginalPage() {
        val urls = mutableListOf<String>()
        val source = CollegeContentSource { url, mime ->
            urls += url
            if (mime == "application/json") throw IOException("Source returned 406")
            article("<p>Original publication</p>")
        }
        assertEquals("Original publication",source.fetch(page,"cached-notice-title").text)
        assertTrue(urls.first().startsWith("https://jdsgcollege.edu.in/wp-json/wp/v2/pages?slug=academic-calendar-2&"))
        assertEquals(page,urls[1])
        urls.clear()
        assertEquals("Original publication",source.fetch(page,"123").text)
        assertTrue(urls.first().contains("/posts/123?"))
    }

    @Test fun invalidArticleTargetNeverMakesARequest() {
        var calls = 0
        val source = CollegeContentSource { _, _ -> calls++; "" }
        listOf("https://jdsgcollege.edu.in.evil.test/abc/","https://jdsgcollege.edu.in/wp-admin/","https://jdsgcollege.edu.in/about/?action=delete","https://jdsgcollege.edu.in/../a","javascript:void(0)").forEach { assertThrows(IOException::class.java) { source.fetch(it) } }
        assertEquals(0,calls)
    }
}
