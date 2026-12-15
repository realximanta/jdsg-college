package edu.jdsgcollege.bokakhat

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class CampusNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun guestCanBrowseNoticesAndAccount() {
        compose.onNodeWithText("Welcome to JDSG.").assertExists()
        compose.onAllNodesWithText("Notices").onLast().performClick()
        compose.onNodeWithText("Live notices are not connected").assertExists()
        compose.onNodeWithText("Account").performClick()
        compose.onNodeWithText("Browsing as a guest").assertExists()
    }
}
