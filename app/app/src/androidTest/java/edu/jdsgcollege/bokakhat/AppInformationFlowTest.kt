package edu.jdsgcollege.bokakhat

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

class AppInformationFlowTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private fun resetComfort() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue(context.getSharedPreferences("campus_reading_v1", Context.MODE_PRIVATE).edit().clear().commit())
    }
    private val cleanComfort = object : ExternalResource() {
        override fun before() = resetComfort()
        override fun after() = resetComfort()
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(cleanComfort).around(compose)

    private fun back() = compose.onNodeWithContentDescription("Back").performClick()

    @Test fun appOwnershipAndPrivacyAreNativeAndReturnToTheirEntryScreen() {
        compose.onNodeWithTag("nav-Account").performClick()
        compose.onNodeWithTag("account-about").performScrollTo().performClick()
        compose.onNodeWithTag("app-about").assertIsDisplayed()
        compose.onNodeWithText("An independent alternative built by a JDSG College student.").assertExists()
        back()
        compose.onNodeWithTag("account-privacy").performScrollTo().performClick()
        compose.onNodeWithTag("app-privacy").assertIsDisplayed()
        compose.onNodeWithText("Delete your companion account").performScrollTo().assertIsDisplayed()
        back()
        compose.onNodeWithTag("account-profile").assertExists()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithTag("settings-privacy").performScrollTo().performClick()
        compose.onNodeWithTag("app-privacy").assertExists()
        back()
        compose.onNodeWithTag("settings-about").performScrollTo().performClick()
        compose.onNodeWithTag("app-about").assertExists()
        back()
        compose.onNodeWithTag("settings-about").assertExists()
        back()
        compose.onNodeWithTag("account-profile").assertExists()
    }

    @Test fun readingPreferencesPersistOnActivityRecreation() {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithTag("larger-text").performScrollTo().assertIsOff().performClick()
        compose.onNodeWithTag("reduce-motion").performScrollTo().assertIsOff().performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("larger-text").performScrollTo().assertIsOn()
        compose.onNodeWithTag("reduce-motion").performScrollTo().assertIsOn()
    }
}
