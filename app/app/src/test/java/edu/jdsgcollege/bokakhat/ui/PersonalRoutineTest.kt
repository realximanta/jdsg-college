package edu.jdsgcollege.bokakhat.ui

import edu.jdsgcollege.bokakhat.core.navigation.collegeLink
import edu.jdsgcollege.bokakhat.feature.campus.*
import org.junit.Assert.*
import org.junit.Test

class PersonalRoutineTest {
    @Test fun clockAndSubjectMustBeValid() {
        assertNull(classError("AI", 6, "00:00", ""))
        assertNull(classError("AI", 0, "23:59", "A-2"))
        listOf("24:00", "12:60", "noon", "9:5").forEach { assertNotNull(classError("AI", 0, it, "")) }
        assertNotNull(classError("  ", 0, "09:30", ""))
        assertNotNull(classError("AI", -1, "09:30", ""))
    }

    @Test fun roomIndexUsesOwnTimetableAndSortsByDayAndTime() {
        val a = CampusClass("a", "AI", 1, "09:00", "Hall A")
        val b = CampusClass("b", "English", 0, "09:30", "hall a")
        val c = CampusClass("c", "History", 0, "08:00", "")
        val all = listOf(a, b, c)
        assertEquals(listOf(c, b, a), sortedRoutine(all))
        assertEquals(listOf(b, a), groupRooms(all, " HALL ").values.single())
        assertEquals(listOf(b, a), groupRooms(all, "enGlIsh").values.single())
        assertTrue(groupRooms(all, "Library").isEmpty())
    }

    @Test fun externalButtonsAllowOnlyCollegeHttps() {
        val home = "https://jdsgcollege.edu.in/"
        assertEquals(home, collegeLink(home))
        assertEquals(home + "?s=admission", collegeLink(home + "?s=admission"))
        listOf("https://other.example/", "http://jdsgcollege.edu.in/", "https://jdsgcollege.edu.in:9199/",
            "https://jdsgcollege.edu.in.other.example/", "intent:open", "https://user@jdsgcollege.edu.in/").forEach {
            assertNull(collegeLink(it))
        }
    }
}
