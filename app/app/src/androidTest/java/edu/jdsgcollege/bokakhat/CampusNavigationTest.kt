package edu.jdsgcollege.bokakhat

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import java.io.File

/**
 * Drives the production Activity with an isolated on-device cache. These two clearly
 * labelled records are test input only; no university accounts, OAuth UI or live website
 * need to be available to CI. No source in main/ can select these records.
 */
class CampusNavigationTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val seed = object : ExternalResource() {
        override fun before() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val rows = JSONArray()
            listOf("41001" to "Exams", "41002" to "General").forEach { (id, category) ->
                rows.put(JSONObject().apply {
                    put("id", id)
                    put("title", "Test fixture: " + category)
                    put("category", category)
                    put("description", "Android instrumentation test input")
                    put("sourceUrl", "https://jdsgcollege.edu.in/?p=$id")
                })
            }
            val feed = JSONObject().put("updatedAt", System.currentTimeMillis()).put("notices", rows)
            assertTrue(context.getSharedPreferences("campus_notice_board_v1", Context.MODE_PRIVATE)
                .edit().clear().putString("feed", feed.toString()).commit())
            assertTrue(context.getSharedPreferences("campus_ui", Context.MODE_PRIVATE).edit().clear().commit())
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(seed).around(compose)

    private fun tab(name: String) = compose.onNodeWithTag("nav-" + name).performClick()
    private fun back() = compose.onNodeWithContentDescription("Back").performClick()
    private fun settings() = compose.onNodeWithContentDescription("Settings").performClick()
    private fun theme(value: String) = compose.onNodeWithTag("theme-" + value).performClick()
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            val directory = requireNotNull(instrumentation.targetContext.getExternalFilesDir("screenshots"))
            assertTrue(directory.isDirectory || directory.mkdirs())
            File(directory, name + ".png").outputStream().use {
                assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            image.recycle()
        }
    }

    @Test fun guestCanReachRealFeaturesWithoutSigningIn() {
        settings()
        theme("Light")
        back()
        compose.onNodeWithText("Campus desk").assertExists()
        capture("01-home")
        tab("Notices")
        compose.onNodeWithTag("notice-search").assertExists()
        capture("02-notices")
        compose.onNodeWithTag("notice-41001").performClick()
        compose.onNodeWithTag("notice-detail-close").assertExists()
        compose.onNodeWithText("Open original notice").assertDoesNotExist()
        compose.onNodeWithTag("notice-detail").assertIsDisplayed()
        capture("03-notice-detail")
        compose.onNodeWithTag("notice-detail-close").performClick()
        tab("Campus")
        compose.onNodeWithTag("campus-routine").assertExists()
        capture("04-campus")
        compose.onNodeWithTag("campus-routine").performScrollTo().performClick()
        compose.onNodeWithTag("add-class").assertExists()
        capture("05-routine")
        back()
        compose.onNodeWithTag("campus-room").performScrollTo().performClick()
        compose.onNodeWithTag("room-search").assertExists()
        capture("06-rooms")
        back()
        compose.onNodeWithTag("campus-about").performScrollTo().performClick()
        compose.onNodeWithTag("campus-college-reader").assertIsDisplayed()
        capture("07-about")
        back()
        compose.onNodeWithTag("campus-admissions").performScrollTo().performClick()
        compose.onNodeWithTag("campus-admissions-reader").assertIsDisplayed()
        back()
        compose.onNodeWithTag("campus-calendar").performScrollTo().performClick()
        compose.onNodeWithTag("campus-calendar-reader").assertIsDisplayed()
        back()
        compose.onNodeWithTag("campus-website").performScrollTo().assertHasClickAction()
        tab("Account")
        compose.onNodeWithText("Browsing as a guest").assertExists()
        capture("08-account")
        compose.onNodeWithText("Sign-in options").performScrollTo().performClick()
        compose.onNodeWithTag("account-google").assertExists()
        capture("09-sign-in")
        back()
        compose.onNodeWithTag("account-profile").performScrollTo().performClick()
        compose.onNodeWithTag("role-student").assertIsSelected()
        compose.onNodeWithTag("role-teacher").performClick().assertIsSelected()
        capture("10-profile-requirements")
        back()
        settings()
        compose.onNodeWithTag("theme-Light").assertIsSelected()
        capture("11-settings")
        theme("Dark")
        back()
        tab("Home")
        capture("12-home-dark")
    }

    @Test fun noticeSearchAndBookmarksUsePersistentCache() {
        tab("Notices")
        compose.onNodeWithTag("bookmark-41001").performClick()
        compose.onNodeWithText("Saved").performClick()
        compose.onNodeWithTag("notice-41001").assertExists()
        compose.onNodeWithTag("notice-41002").assertDoesNotExist()
        tab("Home")
        tab("Notices")
        compose.onNodeWithTag("notice-41001").assertExists()
        compose.onNodeWithTag("notice-search").performTextInput("no matching fixture")
        compose.onNodeWithTag("notice-41001").assertDoesNotExist()
        compose.onNodeWithTag("notice-search").performTextClearance()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("notice-41001").assertExists()
        compose.onNodeWithContentDescription("Remove bookmark").assertExists()
    }

    @Test fun homeNoticeOpensNativeReaderAndBackReturnsToBoard() {
        compose.onNodeWithText("Test fixture: Exams").performScrollTo().performClick()
        compose.onNodeWithTag("notice-detail").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back to notices").assertIsDisplayed()
        compose.onNodeWithTag("detail-bookmark").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("notice-detail").assertIsDisplayed()
        androidx.test.espresso.Espresso.pressBack()
        compose.onNodeWithTag("notice-detail").assertDoesNotExist()
        compose.onNodeWithTag("notice-search").assertExists()
        compose.onNodeWithTag("bookmark-41001").assertContentDescriptionEquals("Remove bookmark")
    }

    @Test fun noticeReaderClosePreservesBoardQuery() {
        tab("Notices")
        compose.onNodeWithTag("notice-search").performTextInput("Exams")
        compose.onNodeWithTag("notice-41002").assertDoesNotExist()
        compose.onNodeWithTag("notice-41001").performClick()
        compose.onNodeWithTag("notice-detail-close").performClick()
        compose.onNodeWithTag("notice-search").assertTextContains("Exams")
        compose.onNodeWithTag("notice-41001").assertExists()
        compose.onNodeWithTag("notice-41002").assertDoesNotExist()
    }

    @Test fun themePersistsAcrossActivityRecreation() {
        settings()
        theme("Dark")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("theme-Dark").assertIsSelected()
        theme("System")
    }
}
