package edu.jdsgcollege.bokakhat

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class CampusNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun tab(name: String) = compose.onNodeWithTag("nav-" + name).performClick()
    private fun back() = compose.onNodeWithContentDescription("Back").performClick()
    private fun settings() = compose.onNodeWithContentDescription("Settings").performClick()
    private fun theme(value: String) = compose.onNodeWithTag("theme-" + value).performClick()
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val directory = requireNotNull(instrumentation.targetContext.getExternalFilesDir("screenshots"))
        assertTrue(directory.isDirectory || directory.mkdirs())
        File(directory, name + ".png").outputStream().use {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        image.recycle()
    }

    @Test fun guestNavigationAndScreenCaptures() {
        settings()
        theme("Light")
        back()
        compose.onNodeWithText("Welcome to JDSG.").assertIsDisplayed()
        capture("01-home")
        tab("Notices")
        compose.onNodeWithText("Live notices are not connected").assertExists()
        capture("02-notices")
        compose.onNodeWithTag("notice-preview").performClick()
        compose.onNodeWithTag("notice-sample-1").assertExists()
        capture("03-notices-demo")
        compose.onNodeWithTag("notice-sample-1").performClick()
        compose.onNodeWithText("EXAMPLE NOTICE").assertIsDisplayed()
        capture("04-notice-detail")
        compose.onNodeWithText("Close").performClick()
        tab("Campus")
        compose.onNodeWithText("Explore campus").assertIsDisplayed()
        capture("05-campus")
        compose.onNodeWithText("About the college").performScrollTo().performClick()
        compose.onNodeWithText("About this app").assertExists()
        capture("06-about")
        back()
        tab("Account")
        compose.onNodeWithText("Browsing as a guest").assertIsDisplayed()
        capture("07-account")
        compose.onNodeWithText("Sign-in options").performScrollTo().performClick()
        compose.onNodeWithText("Welcome back.").assertIsDisplayed()
        capture("08-auth")
        back()
        compose.onNodeWithText("Profile preview").performScrollTo().performClick()
        compose.onNodeWithTag("role-student").assertIsSelected()
        capture("09-student-profile")
        compose.onNodeWithTag("role-teacher").performClick()
        compose.onNodeWithTag("role-teacher").assertIsSelected()
        capture("10-teacher-profile")
        back()
        settings()
        compose.onNodeWithTag("theme-Light").assertIsSelected()
        capture("11-settings")
        theme("Dark")
        back()
        tab("Home")
        capture("12-home-dark")
        settings()
        theme("System")
        back()
    }

    @Test fun noticeFiltersAndBookmarksSurviveTabNavigation() {
        tab("Notices")
        compose.onNodeWithTag("notice-preview").performClick()
        compose.onNodeWithTag("bookmark-sample-1").performClick()
        compose.onNodeWithText("Saved").performClick()
        compose.onNodeWithTag("notice-sample-1").assertExists()
        compose.onNodeWithTag("notice-sample-2").assertDoesNotExist()
        tab("Home")
        tab("Notices")
        compose.onNodeWithTag("notice-sample-1").assertExists()
        compose.onNodeWithTag("notice-search").performTextInput("no-match")
        compose.onNodeWithText("No matching notices").assertExists()
    }

    @Test fun themePersistsAcrossActivityRecreation() {
        settings()
        theme("Dark")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("theme-Dark").assertIsSelected()
        theme("System")
    }
}
