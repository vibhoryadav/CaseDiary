package com.casediary.app.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.CaseDiaryApplication
import com.casediary.app.MainActivity
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.reminders.SharedPreferencesReminderPreferences
import com.casediary.app.ui.common.buildShareStrings
import com.casediary.app.ui.theme.AppDarkModePreference
import com.casediary.app.ui.theme.AppThemePalette
import com.casediary.app.util.CaseBriefShareHelper
import com.casediary.app.util.DateFormatters
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class Phase11ChambersUpgradeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: CaseDiaryApplication
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        resetAppLocaleToDefaultForTests(app)
        SharedPreferencesReminderPreferences(app).clearAll()
        app.appContainer.themeController.setPalette(AppThemePalette.DEFAULT)
        app.appContainer.themeController.setDarkMode(AppDarkModePreference.DEFAULT)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @After
    fun tearDown() {
        resetAppLocaleToDefaultForTests(app)
        SharedPreferencesReminderPreferences(app).clearAll()
        app.appContainer.themeController.setPalette(AppThemePalette.DEFAULT)
        app.appContainer.themeController.setDarkMode(AppDarkModePreference.DEFAULT)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @Test
    fun paletteSwitcherDisplayModesFiltersCalendarAndChecklistWorkEndToEnd() {
        val today = LocalDate.now(app.appContainer.clock)
        runBlocking {
            app.appContainer.caseRepository.saveCase(
                LegalCase(
                    title = "Bhatia vs. DDA",
                    caseNumber = "WP(C)/701/2026",
                    cnr = "DLHC010077112026",
                    court = "High Court of Delhi",
                    courtRoom = "Court 9",
                    clientName = "Nikhil Bhatia",
                    opposingCounsel = "Adv. R. Malhotra",
                    phone = "+919810012345",
                    stage = "Admission",
                    isUrgent = false,
                    nextDate = today,
                ),
            )
        }

        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Bhatia vs. DDA").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Toggle calendar strip, pick Today's date, verify filter, and confirm "All" chip clears the hidden date filter
        composeRule.onNodeWithTag("calendar_toggle_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("cause_list_calendar_strip").assertIsDisplayed()
        val todayFormatted = DateFormatters.formatDisplayDate(today)
        composeRule.onNodeWithContentDescription("$todayFormatted, 1 scheduled hearing").performClick()
        composeRule.onNodeWithTag("calendar_toggle_button").performClick()

        // 2. Add an urgent case using expanded advocate fields inside More details (default tomorrow)
        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.onNodeWithTag("field_title").performTextInput("Kapur vs. State")
        composeRule.onNodeWithTag("field_court").performTextInput("Patiala House Courts")
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_case_number").performScrollTo().performTextInput("CR/88/2026")
        composeRule.onNodeWithTag("field_court_room").performScrollTo().performTextInput("Room 18")
        composeRule.onNodeWithTag("field_stage").performScrollTo().performTextInput("Bail Arguments")
        composeRule.onNodeWithTag("field_opposing_counsel").performScrollTo().performTextInput("APP State")
        composeRule.onNodeWithTag("field_urgent_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_case_button").performClick()

        // Because today's date filter is active, tapping "All" clears the hidden date filter and shows Kapur vs. State
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasTestTag("filter_chip_all"))
        composeRule.onNodeWithTag("filter_chip_all").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Kapur vs. State").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Test Urgent filter pill & Court filter pill
        composeRule.onNodeWithTag("filter_chip_urgent").performClick()
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasText("Kapur vs. State"))
        composeRule.onNodeWithText("Kapur vs. State").assertIsDisplayed()
        composeRule.onAllNodesWithText("Bhatia vs. DDA").assertCountEquals(0)

        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasTestTag("filter_chip_all"))
        composeRule.onNodeWithTag("filter_chip_all").performClick()
        composeRule.onNodeWithText("High Court of Delhi").performScrollTo().performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Kapur vs. State").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Bhatia vs. DDA").assertIsDisplayed()
        composeRule.onAllNodesWithText("Kapur vs. State").assertCountEquals(0)

        composeRule.onNodeWithTag("filter_chip_all").performScrollTo().performClick()
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasText("Bhatia vs. DDA"))
        composeRule.onNodeWithText("Bhatia vs. DDA").assertIsDisplayed()

        // Verify Android resource strings format shared cause list cleanly with spaces (AAPT2 regression check)
        val formattedShare = CaseBriefShareHelper.formatDailyCauseList(
            today = today,
            overdueCases = listOf(
                LegalCase(
                    id = 99L,
                    title = "Kapur vs. State",
                    caseNumber = "CR/88/2026",
                    court = "Patiala House Courts",
                    courtRoom = "Room 18",
                    clientName = "",
                    stage = "Bail Arguments",
                    isUrgent = true,
                    nextDate = today.minusDays(1),
                ),
            ),
            todayCases = emptyList(),
            strings = buildShareStrings(app),
        )
        assertTrue(formattedShare.contains("[URGENT] [CR/88/2026] Kapur vs. State"))
        assertTrue(formattedShare.contains(" • Bail Arguments"))

        // 4. Open Case Detail -> add, complete & delete task, toggle Urgent off/on, record hearing with quick notes + stage
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasText("Kapur vs. State"))
        composeRule.onNodeWithText("Kapur vs. State").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Room 18").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Room 18").assertIsDisplayed()
        composeRule.onNodeWithText("APP State").assertIsDisplayed()

        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("toggle_urgent_button"))
        composeRule.onNodeWithTag("toggle_urgent_button").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Flag urgent").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("toggle_urgent_button").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Clear urgent").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("prep_checklist_section"))
        composeRule.onNodeWithText("Preparation checklist").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("field_new_task"))
        composeRule.onNodeWithTag("field_new_task").performTextInput("Attach Vakalatnama")
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("add_task_button"))
        composeRule.onNodeWithTag("add_task_button").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Attach Vakalatnama").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("field_new_task"))
        composeRule.onNodeWithTag("field_new_task").performTextInput("Temporary note")
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("add_task_button"))
        composeRule.onNodeWithTag("add_task_button").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Temporary note").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Delete task: Temporary note").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Temporary note").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("0 of 1 completed"))
        composeRule.onNodeWithText("0 of 1 completed").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("Attach Vakalatnama"))
        composeRule.onNodeWithText("Attach Vakalatnama").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("1 of 1 completed").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify all clickable nodes on detail screen remain labeled
        assertEveryClickableHasLabel()

        // Record hearing using quick outcome snippet & stage chip
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()
        composeRule.onNodeWithText("Notice issued").performScrollTo().performClick()
        composeRule.onNodeWithText("Orders").performScrollTo().performClick()
        composeRule.onNodeWithText("+14 days").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()

        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithTag("hearing_saved_feedback").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("Notice issued"))
        composeRule.onNodeWithText("Notice issued").assertIsDisplayed()

        // Return to Home and verify "Prep complete" pill shows on the card
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Prep complete").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Prep complete").assertIsDisplayed()

        // 5. Open Settings, test switching all 4 Royal Palettes + Dark mode, and verify persistence across Activity recreate
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("mode_option_dark").performScrollTo().performClick()
        composeRule.onNodeWithTag("palette_option_clean_legal_tech").performScrollTo().performClick()
        assertEquals(AppThemePalette.CLEAN_LEGAL_TECH, app.appContainer.themeController.selection.value.palette)
        composeRule.onNodeWithTag("palette_option_brutalist_monochrome").performScrollTo().performClick()
        assertEquals(AppThemePalette.BRUTALIST_MONOCHROME, app.appContainer.themeController.selection.value.palette)
        composeRule.onNodeWithTag("palette_option_modern_corporate").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(AppThemePalette.MODERN_CORPORATE, app.appContainer.themeController.selection.value.palette)
        assertEquals(AppDarkModePreference.DARK, app.appContainer.themeController.selection.value.darkMode)
        assertEveryClickableHasLabel()

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(AppThemePalette.MODERN_CORPORATE, app.appContainer.themeController.selection.value.palette)
        assertEquals(AppDarkModePreference.DARK, app.appContainer.themeController.selection.value.darkMode)
    }

    private fun assertEveryClickableHasLabel() {
        composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes().forEach { node ->
            val hasText = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }
                .any { it.text.isNotBlank() }
            val hasDesc = node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
                .any { it.isNotBlank() }
            val hasEditable = SemanticsProperties.EditableText in node.config
            assertTrue("Clickable node lacks accessible label: ${node.config}", hasText || hasDesc || hasEditable)
        }
    }
}
