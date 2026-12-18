package edu.jdsgcollege.bokakhat.ui

import edu.jdsgcollege.bokakhat.feature.notices.*
import org.junit.Assert.assertEquals
import org.junit.Test

class NoticeFilterTest {
    private val data = listOf(Notice("a", "Exam", "Exams", "Schedule"), Notice("b", "Admission", "Admissions", "Form"))
    @Test fun searchIsCaseInsensitiveAndTrimmed() {
        assertEquals(listOf("a"), filterNotices(data, " EXAM ", "All", emptySet(), false).map { it.id })
    }
    @Test fun categoryAndSavedFiltersCombine() {
        assertEquals(emptyList<Notice>(), filterNotices(data, "", "Exams", setOf("b"), true))
        assertEquals(listOf("b"), filterNotices(data, "", "Admissions", setOf("b"), true).map { it.id })
    }
    @Test fun emptyFeedStaysEmpty() {
        assertEquals(emptyList<Notice>(), filterNotices(emptyList(), "", "All", emptySet(), false))
    }
}
