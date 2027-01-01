package com.casediary.app.ui

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.data.db.CaseDiaryDatabase
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.di.AppContainer
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.ui.theme.CaseDiaryTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class Phase3HearingUpdatesUiTest {

    companion object {
        @JvmStatic
        @BeforeClass
        fun resetLocaleBeforeClass() {
            resetAppLocaleToDefaultForTests(ApplicationProvider.getApplicationContext())
        }
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbFile: File = context.getDatabasePath("casediary-phase3-ui-test.db")
    private var openDb: CaseDiaryDatabase? = null

    @After
    fun tearDown() {
        openDb?.close()
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
    }

    @Test
    fun multipleHearingsCloseReopenEditClosedAndPersistOnDisk() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name)
            .addMigrations(CaseDiaryDatabase.MIGRATION_1_2, CaseDiaryDatabase.MIGRATION_2_3, CaseDiaryDatabase.MIGRATION_3_4)
            .build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        runBlocking {
            repository.saveCase(
                LegalCase(
                    title = "Sharma vs. Verma",
                    caseNumber = "CS/218/2026",
                    court = "District Court, Saket",
                    clientName = "Rajesh Sharma",
                    nextDate = LocalDate.of(2026, 12, 28),
                ),
            )
        }

        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = repository,
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = container)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Sharma vs. Verma").fetchSemanticsNodes().isNotEmpty()
        }

        // Initially in Overdue
        composeRule.onNodeWithTag("section_overdue").assertIsDisplayed()
        composeRule.onNodeWithText("Sharma vs. Verma").performClick()

        // First hearing update: check blank validation first, then record 28 Dec -> 12 Jan 2027
        composeRule.onNodeWithTag("record_hearing_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Please record what happened at this hearing.").assertIsDisplayed()

        composeRule.onNodeWithText("Hearing date moving to history: 28 Dec 2026").assertIsDisplayed()
        composeRule.onNodeWithTag("field_hearing_summary")
            .performTextInput("Witness examined")
        composeRule.onNodeWithTag("field_hearing_next_date").performScrollTo().performClick()
        composeRule.onNodeWithText("Tuesday, January 12, 2027").performClick()
        composeRule.onNodeWithTag("hearing_date_picker_confirm").performClick()
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()

        // Second hearing update: 12 Jan 2027 -> 20 Jan 2027
        composeRule.onNodeWithTag("record_hearing_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Hearing date moving to history: 12 Jan 2027").assertIsDisplayed()
        composeRule.onNodeWithTag("field_hearing_summary")
            .performTextInput("Arguments heard in part")
        composeRule.onNodeWithTag("field_hearing_next_date").performScrollTo().performClick()
        composeRule.onNodeWithText("Wednesday, January 20, 2027").performClick()
        composeRule.onNodeWithTag("hearing_date_picker_confirm").performClick()
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()

        // Both old dates must remain in history and current date must be 20 Jan 2027
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("20 Jan 2027"))
        composeRule.onNodeWithText("20 Jan 2027").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("Arguments heard in part"))
        composeRule.onNodeWithText("12 Jan 2027").assertIsDisplayed()
        composeRule.onNodeWithText("Arguments heard in part").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("Witness examined"))
        composeRule.onNodeWithText("28 Dec 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Witness examined").assertIsDisplayed()

        // Mark case closed with blank note -> defaults to "Case marked closed"
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("mark_closed_button"))
        composeRule.onNodeWithTag("mark_closed_button").performClick()
        composeRule.onNodeWithTag("confirm_close_case_button").performClick()

        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("closed_status_badge"))
        composeRule.onNodeWithTag("closed_status_badge").assertIsDisplayed()
        composeRule.onAllNodesWithText("Record hearing").assertCountEquals(0)
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("Case marked closed"))
        composeRule.onNodeWithText("Case marked closed").assertIsDisplayed()

        // Editing a closed case shows "Last hearing date *" and keeps it closed
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("edit_case_button"))
        composeRule.onNodeWithTag("edit_case_button").performClick()
        composeRule.onNodeWithText("Last hearing date *").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("save_case_button").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("closed_status_badge"))
        composeRule.onNodeWithTag("closed_status_badge").assertIsDisplayed()

        // Navigate back to Home: case is under Closed section and out of active sections
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithTag("section_closed").assertIsDisplayed()
        composeRule.onAllNodesWithTag("section_overdue").assertCountEquals(0)
        composeRule.onAllNodesWithTag("section_upcoming").assertCountEquals(0)

        // Reopen case from detail screen and verify it moves to Tomorrow (31 Dec 2026)
        composeRule.onNodeWithText("Sharma vs. Verma").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("reopen_case_button"))
        composeRule.onNodeWithTag("reopen_case_button").performClick()
        composeRule.onNodeWithTag("confirm_reopen_case_button").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithTag("section_tomorrow").assertIsDisplayed()
        composeRule.onAllNodesWithTag("section_closed").assertCountEquals(0)
    }
}
