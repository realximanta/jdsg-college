package edu.jdsgcollege.bokakhat

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class PersonalRoutineFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun createFindEditAndRemovePersonalClass() {
        // Unique local input. No network response, live timetable or account is needed.
        val subject = "Studio " + System.nanoTime()
        val room = "North-" + System.nanoTime()
        fun clickTag(tag: String) { compose.onNodeWithTag(tag).performClick() }
        fun back() { compose.onNodeWithContentDescription("Back").performClick() }
        clickTag("nav-Campus")
        compose.onNodeWithTag("campus-routine").performScrollTo().performClick()
        clickTag("add-class")
        compose.onNodeWithTag("field-subject").performTextInput(subject)
        compose.onNodeWithTag("field-time").performTextInput("10:40")
        compose.onNodeWithTag("field-room").performTextInput(room)
        clickTag("save-class")
        compose.onNodeWithText(subject).assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(subject).assertExists()
        back()
        compose.onNodeWithTag("campus-room").performScrollTo().performClick()
        compose.onNodeWithTag("room-search").performTextInput(room)
        compose.onNodeWithText("Monday · 10:40  /  " + subject).assertExists()
        back()
        compose.onNodeWithTag("campus-routine").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Edit " + subject).performClick()
        compose.onNodeWithTag("field-time").performTextReplacement("12:30")
        clickTag("save-class")
        compose.onNodeWithText("12:30").assertExists()
        compose.onNodeWithContentDescription("Remove " + subject).performClick()
        compose.onNodeWithText("Remove", useUnmergedTree = true).performClick()
        compose.onNodeWithText(subject).assertDoesNotExist()
    }
}
