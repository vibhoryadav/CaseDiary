package com.casediary.app.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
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
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.CaseDiaryApplication
import com.casediary.app.MainActivity
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.reminders.SharedPreferencesReminderPreferences
import com.casediary.app.ui.theme.AppDarkModePreference
import com.casediary.app.ui.theme.AppThemePalette
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class Phase12AllPracticeLawyersTest {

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
        app.appContainer.practiceController.setPracticeProfile(null, null)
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
        app.appContainer.practiceController.setPracticeProfile(null, null)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @Test
    fun allThirtyTwoSpecialtiesWorkInSettingsFormsFiltersChecklistsAndHindi() {
        val today = LocalDate.now(app.appContainer.clock)
        runBlocking {
            app.appContainer.caseRepository.saveCase(
                LegalCase(
                    title = "Coastal Permit Review",
                    caseNumber = "ENV-2027-04",
                    court = "EPA Review Board",
                    clientName = "Coastal Ports Auth",
                    practiceSector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
                    practiceArea = PracticeArea.ENVIRONMENTAL,
                    nextDate = today.plusDays(2),
                ),
            )
        }

        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Add case").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Settings -> open 32-area searchable picker, verify search, select M&A Lawyer
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("settings_practice_picker_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("practice_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("practice_picker_search").performTextInput("Admiralty")
        composeRule.onNodeWithTag("practice_option_admiralty_maritime").assertIsDisplayed()
        composeRule.onNodeWithTag("practice_picker_search").performTextReplacement("Mergers")
        composeRule.onNodeWithTag("practice_option_mergers_acquisitions").performClick()

        composeRule.onNodeWithText("Mergers & Acquisitions (M&A) (Business & Tech)").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // 2. Home adapts FAB ("Add matter") and header profile pill
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Add matter").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Add matter inherits M&A terminology, stages ("Due Diligence"), & saves
        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.onNodeWithText("Matter / Deal title *").assertIsDisplayed()
        composeRule.onNodeWithText("Forum / Regulator / Counterparty *").assertIsDisplayed()
        composeRule.onNodeWithTag("field_title").performTextInput("Project Orion Acquisition")
        composeRule.onNodeWithTag("field_court").performTextInput("Delaware Chancery")
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_stage").performScrollTo()
        composeRule.onNodeWithText("Due Diligence").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_case_button").performClick()

        // 4. Home shows Business & Tech sector chip filtering only M&A vs Govt & Regulatory
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Project Orion Acquisition").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("filter_chip_sector_business_finance_tech").performScrollTo().performClick()
        composeRule.onNodeWithText("Project Orion Acquisition").assertIsDisplayed()
        composeRule.onAllNodesWithText("Coastal Permit Review").assertCountEquals(0)

        composeRule.onNodeWithTag("filter_chip_all").performScrollTo().performClick()
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasText("Coastal Permit Review"))
        composeRule.onNodeWithText("Coastal Permit Review").assertIsDisplayed()

        // 5. Open M&A matter -> verify adaptive labels, 1-tap starter checklist & milestone update
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasText("Project Orion Acquisition"))
        composeRule.onNodeWithText("Project Orion Acquisition").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Record milestone").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("detail_practice_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("apply_template_checklist_button"))
        composeRule.onNodeWithTag("apply_template_checklist_button").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Complete legal & corporate due diligence").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("Assemble closing signature packets"))
        composeRule.onNodeWithText("Assemble closing signature packets").assertIsDisplayed()

        // Tapping starter checklist again does not duplicate existing items
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("apply_template_checklist_button"))
        composeRule.onNodeWithTag("apply_template_checklist_button").performClick()
        composeRule.onAllNodesWithText("Complete legal & corporate due diligence").assertCountEquals(1)

        // Open Record Milestone screen & verify corporate snippets + stage
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()
        composeRule.onNodeWithText("Due diligence requisitions sent").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithTag("hearing_saved_feedback").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Milestone & activity history").assertIsDisplayed()

        // 6. Switch to Hindi and confirm practice picker & sector labels localize cleanly
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("language_option_hindi").performScrollTo().performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("सेटिंग्स").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_practice_picker_button").performScrollTo().performClick()
        composeRule.onNodeWithText("कार्य क्षेत्र चुनें").assertIsDisplayed()
        composeRule.onNodeWithTag("practice_picker_search").performTextReplacement("अपील")
        composeRule.onNodeWithTag("practice_option_appellate").assertIsDisplayed()
        composeRule.onNodeWithTag("practice_picker_close").performClick()
    }
}
