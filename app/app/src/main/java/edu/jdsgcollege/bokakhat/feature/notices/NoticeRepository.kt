package edu.jdsgcollege.bokakhat.feature.notices

import java.net.URI

internal data class Notice(
    val id: String, val title: String, val category: String, val description: String,
    val sourceUrl: String = "", val publishedAt: String = ""
)

internal data class NoticeFeed(val notices: List<Notice>, val updatedAt: Long, val stale: Boolean = false)
internal const val FRESH_FOR_MS = 15 * 60_000L

internal fun NoticeFeed.isFresh(now: Long): Boolean = !stale && now - updatedAt in 0 until FRESH_FOR_MS

internal fun filterNotices(notices: List<Notice>, query: String, category: String, saved: Set<String>, onlySaved: Boolean): List<Notice> =
    notices.filter { n -> (category == "All" || n.category == category) &&
        (!onlySaved || n.id in saved) && (n.title.contains(query.trim(), true) || n.description.contains(query.trim(), true)) }

// Links open only official article pages, never a URI scheme or foreign host from feed JSON.
internal fun officialNoticeUrl(raw: String): String? {
    if (raw.length !in 1..2048) return null
    return runCatching { URI(raw) }.getOrNull()?.takeIf {
        it.scheme.equals("https", true) && it.host.equals("jdsgcollege.edu.in", true) &&
            it.rawUserInfo == null && it.port in listOf(-1, 443) &&
            (!it.rawPath.isNullOrBlank() && it.rawPath != "/" || it.rawQuery?.matches(Regex("p=[1-9][0-9]*")) == true)
    }?.toASCIIString()
}

internal fun noticeCategory(title: String): String = when {
    Regex("""\b(admissions?|enrolment|enrollment)\b""", RegexOption.IGNORE_CASE).containsMatchIn(title) -> "Admissions"
    Regex("""\b(exams?|examinations?|results?)\b""", RegexOption.IGNORE_CASE).containsMatchIn(title) -> "Exams"
    else -> "General"
}

internal interface NoticeStorage {
    var feed: NoticeFeed?
    var bookmarks: List<Notice>
}

internal fun interface NoticeSource { fun fetch(): NoticeFeed }

/** The feed and bookmark snapshots are separate. A rotating source never deletes a saved notice. */
internal class NoticeRepository(private val store: NoticeStorage, private val source: NoticeSource) {
    val cached: NoticeFeed? get() = store.feed
    val saved: List<Notice> get() = store.bookmarks

    /** Blocking I/O; caller must use an IO dispatcher. Failed fetch does not modify the cache. */
    fun refresh(): NoticeFeed = source.fetch().also { store.feed = it }

    fun toggleSaved(id: String): Boolean {
        val current = saved
        if (current.any { it.id == id }) {
            store.bookmarks = current.filterNot { it.id == id }
            return true
        }
        val notice = cached?.notices?.find { it.id == id } ?: return false
        if (current.size >= 500) return false
        store.bookmarks = listOf(notice) + current
        return true
    }
}

/** Ignore initial sync and historical/backfilled entries. Return only a count for private lock screens. */
internal fun newNoticeCount(previous: NoticeFeed?, next: NoticeFeed): Int {
    if (previous == null || next.stale) return 0
    val listed = previous.notices.map { it.id }.toSet()
    return next.notices.count { n ->
        n.id !in listed && runCatching { java.time.Instant.parse(n.publishedAt).toEpochMilli() > previous.updatedAt }.getOrDefault(false)
    }
}
