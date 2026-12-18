package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppCrashReproTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchAndNavigateAllScreens() {
        composeTestRule.waitForIdle()
        // Wait briefly for coroutine initialization
        Thread.sleep(300)
        composeTestRule.waitForIdle()

        // Try switching across bottom nav tabs
        listOf("Books", "Scan ToC", "Novels", "Stats", "Today").forEach { label ->
            val nodes = composeTestRule.onAllNodesWithText(label).fetchSemanticsNodes()
            if (nodes.isNotEmpty()) {
                composeTestRule.onAllNodesWithText(label).onFirst().performClick()
                composeTestRule.waitForIdle()
            }
        }

        // Open settings
        composeTestRule.onNodeWithTag("top_settings_btn").performClick()
        composeTestRule.waitForIdle()
    }
}
