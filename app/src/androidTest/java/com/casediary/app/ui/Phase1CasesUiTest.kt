package com.casediary.app.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.data.db.CaseDiaryDatabase
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.di.AppContainer
import com.casediary.app.ui.theme.CaseDiaryTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class Phase1CasesUiTest {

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
    private val dbFile: File = context.getDatabasePath("casediary-ui-test.db")
    private var openDb: CaseDiaryDatabase? = null

    @After
    fun tearDown() {
        openDb?.close()
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
    }

    @Test
    fun validationErrorsAndDatePickerAddEditDeleteWithConfirmation() {
        dbFile.delete()
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = OfflineCaseRepository(db.caseDao(), fixedClock),
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = container)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("add_case_fab").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("add_case_fab").performClick()

        // Verify validation errors appear only for required fields (title and court)
        composeRule.onNodeWithTag("save_case_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Case title is required.").assertIsDisplayed()
        composeRule.onNodeWithText("Court name is required.").assertIsDisplayed()

        // Fill required fields first, then expand More details for optional fields
        composeRule.onNodeWithTag("field_title").performTextInput("Sharma vs. Verma")
        composeRule.onNodeWithTag("field_court").performTextInput("District Court, Saket")
        composeRule.onNodeWithTag("field_next_date").performScrollTo().performClick()
        composeRule.onNodeWithText("Monday, December 28, 2026").performClick()
        composeRule.onNodeWithTag("date_picker_confirm").performClick()

        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_case_number").performScrollTo().performTextInput("CS/218/2026")
        composeRule.onNodeWithTag("field_cnr").performScrollTo().performTextInput("DLST010012342026")
        composeRule.onNodeWithTag("field_client_name").performScrollTo().performTextInput("Rajesh Sharma")
        composeRule.onNodeWithTag("field_phone").performScrollTo().performTextInput("9810012345")
        composeRule.onNodeWithTag("field_notes").performScrollTo().performTextInput("Bring sale deed")
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_case_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("add_case_fab").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Sharma vs. Verma").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Sharma vs. Verma").assertIsDisplayed()
        composeRule.onNodeWithText("28 Dec 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Sharma vs. Verma").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("case_detail_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("edit_case_button"))
        composeRule.onNodeWithTag("edit_case_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("field_court").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("field_court").performTextReplacement("High Court of Delhi")
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_case_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("case_detail_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("High Court of Delhi").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("delete_case_button"))
        composeRule.onNodeWithTag("delete_case_button").performClick()

        composeRule.onNodeWithTag("cancel_delete_button").performClick()
        composeRule.onNodeWithText("High Court of Delhi").assertIsDisplayed()

        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("delete_case_button"))
        composeRule.onNodeWithTag("delete_case_button").performClick()
        composeRule.onNodeWithTag("confirm_delete_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("No cases saved yet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No cases saved yet").assertIsDisplayed()
    }

    @Test
    fun threeCasesDisplaySortedByDateInUiAndSurviveDatabaseReopen() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db1 = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db1
        val repo1 = OfflineCaseRepository(db1.caseDao(), fixedClock)

        kotlinx.coroutines.runBlocking {
            repo1.saveCase(
                com.casediary.app.domain.model.LegalCase(
                    title = "Third Date Case",
                    caseNumber = "WP/3/2026",
                    court = "High Court",
                    clientName = "Client Three",
                    nextDate = java.time.LocalDate.of(2027, 1, 15),
                ),
            )
            repo1.saveCase(
                com.casediary.app.domain.model.LegalCase(
                    title = "First Date Case",
                    caseNumber = "CR/1/2026",
                    court = "Saket",
                    clientName = "Client One",
                    nextDate = java.time.LocalDate.of(2026, 12, 31),
                ),
            )
            repo1.saveCase(
                com.casediary.app.domain.model.LegalCase(
                    title = "Second Date Case",
                    caseNumber = "CS/2/2026",
                    court = "Patiala House",
                    clientName = "Client Two",
                    nextDate = java.time.LocalDate.of(2027, 1, 4),
                ),
            )
        }
        db1.close()

        val db2 = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db2
        val container2 = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = OfflineCaseRepository(db2.caseDao(), fixedClock),
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = container2)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("First Date Case").fetchSemanticsNodes().isNotEmpty()
        }

        val firstTop = composeRule.onNodeWithText("First Date Case").fetchSemanticsNode().boundsInRoot.top
        val secondTop = composeRule.onNodeWithText("Second Date Case").fetchSemanticsNode().boundsInRoot.top
        val thirdTop = composeRule.onNodeWithText("Third Date Case").fetchSemanticsNode().boundsInRoot.top
        assertTrue(firstTop < secondTop && secondTop < thirdTop)
    }

    @Test
    fun addMinimalCaseWithoutMoreDetailsRendersDetailAndDeleteSafely() {
        dbFile.delete()
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = OfflineCaseRepository(db.caseDao(), fixedClock),
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = container)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("add_case_fab").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("add_case_fab").performClick()

        // More details starts collapsed; only title, court, and date are shown first with fixed bottom Save button
        composeRule.onNodeWithTag("more_details_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("save_case_button").assertIsDisplayed()
        composeRule.onNodeWithTag("field_title").performTextInput("Urgent Bail Matter")
        composeRule.onNodeWithTag("field_court").performTextInput("High Court of Delhi")
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_case_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("add_case_fab").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Urgent Bail Matter").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Urgent Bail Matter").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("case_detail_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("High Court of Delhi").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("delete_case_button"))
        composeRule.onNodeWithTag("delete_case_button").performClick()
        composeRule.onNodeWithText(
            "This will permanently remove \"Urgent Bail Matter\" and its hearing history from this device.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("No cases saved yet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No cases saved yet").assertIsDisplayed()
    }
}
