package com.eduvault

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EduVaultAppUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appStartsOnHomeDashboardAndNavigatesAllCoreFlows() {
        // Opens directly to Home Dashboard (no login/signup)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Academic Overview").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("EduVault").assertIsDisplayed()
        composeRule.onNodeWithText("122").assertIsDisplayed()

        // Navigate to Explore -> Semester 1 -> Matrices and Calculus -> Unit 1
        composeRule.onNodeWithText("Explore").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Semester 1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Semester 1").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Matrices and Calculus").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Matrices and Calculus").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Unit 1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Unit 1").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Unit 1 - Matrices.pdf").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Unit 1 - Matrices.pdf").assertIsDisplayed()

        // Navigate to Search tab and verify search results
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithText("Search").performClick()
        composeRule.onNodeWithText("Popular Topics").assertIsDisplayed()
        composeRule.onNodeWithText("DAA").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Design and Analysis of Algorithms").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to My Notes and create a persistent note
        composeRule.onNodeWithText("My Notes").performClick()
        composeRule.onNodeWithContentDescription("Create note").performClick()
        composeRule.onNodeWithText("Note title…").performTextInput("Exam Prep Note")
        composeRule.onNodeWithContentDescription("Save now").performClick()
        composeRule.onNodeWithContentDescription("Save and go back").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Exam Prep Note").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Exam Prep Note").onFirst().assertIsDisplayed()

        // Navigate to Library
        composeRule.onNodeWithText("Library").performClick()
        composeRule.onNodeWithText("Bookmarks").assertIsDisplayed()
        composeRule.onNodeWithText("Downloads").assertIsDisplayed()
    }
}
