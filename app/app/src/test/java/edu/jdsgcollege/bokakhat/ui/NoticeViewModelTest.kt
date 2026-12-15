package edu.jdsgcollege.bokakhat.ui

import edu.jdsgcollege.bokakhat.feature.notices.*
import org.junit.Assert.*
import org.junit.Test

class NoticeViewModelTest {
    @Test fun liveFeedIsNeverPopulatedWithExamples() {
        val model = NoticeViewModel()
        assertTrue(model.filtered.isEmpty())
        model.preview = true
        assertEquals(3, model.filtered.size)
        model.preview = false
        assertTrue(model.filtered.isEmpty())
    }
    @Test fun savedFilteringAndInvalidId() {
        val model = NoticeViewModel()
        model.preview = true
        model.toggleSaved("sample-1")
        model.toggleSaved("unknown")
        model.onlySaved = true
        assertEquals(listOf("sample-1"), model.filtered.map { it.id })
        model.toggleSaved("sample-1")
        assertTrue(model.filtered.isEmpty())
    }
}
