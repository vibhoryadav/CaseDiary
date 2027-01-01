package com.casediary.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.CaseDiaryApplication
import com.casediary.app.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Phase10ProcessRestartTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: CaseDiaryApplication
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @After
    fun tearDown() {
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @Test
    fun realMainActivityRecreationPersistsAddedCaseThroughAppDatabaseAndDeletesWithConfirmation() {
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Add case").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.onNodeWithTag("field_title").performTextInput("Patel vs. State of Gujarat")
        composeRule.onNodeWithTag("field_court").performTextInput("Sessions Court, Surat")
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_case_number").performScrollTo().performTextInput("CRLA/909/2026")
        composeRule.onNodeWithTag("field_client_name").performScrollTo().performTextInput("Neha Patel")
        composeRule.onNodeWithTag("save_case_button").performClick()

        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Patel vs. State of Gujarat").fetchSemanticsNodes().isNotEmpty()
        }

        // Recreate MainActivity to simulate OS restart / configuration teardown
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Patel vs. State of Gujarat").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Patel vs. State of Gujarat").assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("delete_case_button"))
        composeRule.onNodeWithTag("delete_case_button").performClick()
        composeRule.onNodeWithTag("confirm_delete_button").performClick()

        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("No cases saved yet").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
