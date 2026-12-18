package edu.jdsgcollege.bokakhat.ui

import edu.jdsgcollege.bokakhat.feature.notices.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.Instant

class NoticeRepositoryTest {
    private class Memory : NoticeStorage {
        override var feed: NoticeFeed? = null
        override var bookmarks: List<Notice> = emptyList()
    }
    private val t = Instant.parse("2026-01-01T12:00:00Z").toEpochMilli()
    private fun item(id: String, at: Long = t) = Notice(id, "Notice $id", "General", "Synthetic test fixture",
        "https://jdsgcollege.edu.in/testing-$id/", Instant.ofEpochMilli(at).toString())
    @Test fun saveSurvivesRotationOfSourceAndNewRepository() {
        val store = Memory()
        var next = NoticeFeed(listOf(item("1")), t)
        val repo = NoticeRepository(store) { next }
        assertNull(repo.cached)
        repo.refresh()
        assertTrue(repo.toggleSaved("1"))
        next = NoticeFeed(listOf(item("2")), t + 1000)
        repo.refresh()
        val restored = NoticeRepository(store) { throw IOException() }
        assertEquals(listOf("2"), restored.cached?.notices?.map { it.id })
        assertEquals(listOf(item("1")), restored.saved)
        assertTrue(restored.toggleSaved("1"))
        assertTrue(restored.saved.isEmpty())
        assertFalse(restored.toggleSaved("101"))
    }
    @Test fun failureNeverOverwritesLastSuccessWhileSuccessfulEmptyClearsFeedOnly() {
        val old = NoticeFeed(listOf(item("1")), t)
        val store = Memory().apply { feed = old; bookmarks = old.notices }
        val failing = NoticeRepository(store) { throw IOException("offline") }
        assertTrue(runCatching { failing.refresh() }.isFailure)
        assertEquals(old, store.feed)
        val empty = NoticeFeed(emptyList(), t + 8000)
        NoticeRepository(store) { empty }.refresh()
        assertEquals(empty, store.feed)
        assertEquals(old.notices, store.bookmarks)
    }
    @Test fun alertsNeverForInitialHistoryStaleOrDuplicates() {
        val old = NoticeFeed(listOf(item("1", t - 1000)), t)
        val next = NoticeFeed(listOf(item("3",t + 1000), item("2",t - 5000), item("1", t + 1000)), t + 2000)
        assertEquals(0, newNoticeCount(null, next))
        assertEquals(1, newNoticeCount(old, next))
        assertEquals(0, newNoticeCount(next, next))
        assertEquals(0, newNoticeCount(old, next.copy(stale = true)))
    }
    @Test fun cachedFreshnessHandlesFutureClockAndBackendStaleness() {
        val feed = NoticeFeed(emptyList(), t)
        assertTrue(feed.isFresh(t))
        assertFalse(feed.isFresh(t - 1))
        assertFalse(feed.isFresh(t + FRESH_FOR_MS))
        assertFalse(feed.copy(stale = true).isFresh(t))
    }
    @Test fun deepLinksAreRestrictedToOfficialArticles() {
        val good = "https://jdsgcollege.edu.in/news/some-notice/"
        assertEquals(good, officialNoticeUrl(good))
        assertNotNull(officialNoticeUrl("https://jdsgcollege.edu.in/?p=42"))
        listOf("https://jdsgcollege.edu.in.evil.test/test", "https://fraud.test@jdsgcollege.edu.in/test",
            "javascript:alert(1)", "https://jdsgcollege.edu.in:89/test", "http://jdsgcollege.edu.in/test",
            "https://jdsgcollege.edu.in/").forEach { assertNull(it, officialNoticeUrl(it)) }
    }
    @Test fun labelsAreGuessesFromTitleOnly() {
        assertEquals("Exams", noticeCategory("Final EXAMINATION timetable"))
        assertEquals("Admissions", noticeCategory("Online Admission"))
        assertEquals("General", noticeCategory("Campus programme"))
    }
}
