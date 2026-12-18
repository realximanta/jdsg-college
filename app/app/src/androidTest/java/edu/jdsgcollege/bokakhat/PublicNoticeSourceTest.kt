package edu.jdsgcollege.bokakhat

import edu.jdsgcollege.bokakhat.feature.notices.PublicNoticeSource
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

/** No network or college records. Exercise the same JSON contracts with the Android JSON runtime. */
class PublicNoticeSourceTest {
    private val t = Instant.parse("2026-01-05T00:00:00Z").toEpochMilli()
    @Test fun directSourceDiscoversExactCategoryAndReadsOnlyPublicPostMetadata() {
        val urls = mutableListOf<String>()
        val source = PublicNoticeSource("", { url ->
            urls += url
            if ("categories?" in url) """[{"id":42,"slug":"notifications"}]"""
            else """[{"id":7,"title":{"rendered":"<b>Exam</b> &#8211; A &amp; B"},"link":"https://jdsgcollege.edu.in/?p=7","date_gmt":"2026-01-04T08:30:00"}]"""
        }, { t })
        val feed = source.fetch()
        assertEquals(t, feed.updatedAt)
        assertEquals("Exam – A & B", feed.notices.single().title)
        assertEquals("Exams", feed.notices.single().category)
        assertEquals("2026-01-04T08:30:00Z", feed.notices.single().publishedAt)
        assertEquals(2, urls.size)
        assertTrue("categories=42" in urls.last())
        assertTrue(urls.last().endsWith("_fields=id,title,link,date_gmt"))
    }

    @Test fun noCategoryNeverFallsBackToAllWordPressPosts() {
        val urls = mutableListOf<String>()
        val source = PublicNoticeSource("", { urls += it; """[{"id":1,"slug":"general"}]""" }, { t })
        assertTrue(runCatching { source.fetch() }.isFailure)
        assertEquals(1, urls.size)
    }

    @Test fun workerPreservesStaleStatusAndRejectsUnsafeRows() {
        val source = PublicNoticeSource("https://api.example.org", { url ->
            assertEquals("https://api.example.org/v1/notices", url)
            """{"updatedAt":"2026-01-04T00:00:00Z","stale":true,"notices":[
              {"id":"8","title":"Admission","category":"Admissions","url":"https://jdsgcollege.edu.in/example/","date":"2026-01-03T00:00:00Z"},
              {"id":"9","title":"Invalid","url":"https://elsewhere.example/","date":"2026-01-03T00:00:00Z"}]}"""
        }, { t })
        val snapshot = source.fetch()
        assertTrue(snapshot.stale)
        assertEquals(listOf("8"), snapshot.notices.map { it.id })
    }

    @Test fun completeButInvalidFeedIsNotTreatedAsAnEmptyFeed() {
        fun fetch(rows: String) = PublicNoticeSource("https://api.example.org", {
            """{"updatedAt":"2026-01-04T00:00:00Z","stale":false,"notices":$rows}"""
        }, { t }).fetch()
        assertTrue(fetch("[]").notices.isEmpty())
        assertTrue(runCatching { fetch("""[{"id":"7","title":"Bad link","url":"http://elsewhere.example"}]""") }.isFailure)
    }
}
