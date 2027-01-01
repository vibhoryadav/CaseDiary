package com.casediary.app.ui

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
import org.junit.Assert.assertTrue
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
class Phase2HomeUiTest {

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
    private val dbFile: File = context.getDatabasePath("casediary-phase2-ui-test.db")
    private var openDb: CaseDiaryDatabase? = null

    @After
    fun tearDown() {
        openDb?.close()
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
    }

    @Test
    fun homeGroupsPlaceEachCardUnderCorrectHeaderAndSearchAcrossAllThreeFields() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        runBlocking {
            repository.saveCase(
                LegalCase(
                    title = "State vs. Ajay Kumar",
                    caseNumber = "CR/104/2026",
                    court = "Patiala House Courts",
                    clientName = "Ajay Kumar",
                    nextDate = LocalDate.of(2026, 12, 28),
                ),
            )
            repository.saveCase(
                LegalCase(
                    title = "Sharma vs. Verma",
                    caseNumber = "CS/218/2026",
                    court = "District Court, Saket",
                    clientName = "Rajesh Sharma",
                    nextDate = LocalDate.of(2026, 12, 30),
                ),
            )
            repository.saveCase(
                LegalCase(
                    title = "Mehta vs. Jal Board",
                    caseNumber = "WP/412/2026",
                    court = "High Court of Delhi",
                    clientName = "Anita Mehta",
                    nextDate = LocalDate.of(2026, 12, 31),
                ),
            )
            repository.saveCase(
                LegalCase(
                    title = "Rao vs. Gupta",
                    caseNumber = "FAO/88/2027",
                    court = "Rohini Courts",
                    clientName = "Kiran Rao",
                    nextDate = LocalDate.of(2027, 1, 5),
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
            composeRule.onAllNodesWithText("State vs. Ajay Kumar").fetchSemanticsNodes().isNotEmpty()
        }

        // Only one main Add case button on Home
        composeRule.onAllNodesWithText("Add case").assertCountEquals(1)

        // Verify each card sits strictly below its own section header and overdue card displays text label
        composeRule.onNodeWithTag("section_overdue").assertIsDisplayed()
        composeRule.onNode(
            hasText("Overdue") and hasAnyAncestor(hasTestTag("case_card_1")),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("overdue_badge_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasTestTag("section_today"))
        composeRule.onNodeWithTag("section_today").assertIsDisplayed()
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasTestTag("section_tomorrow"))
        composeRule.onNodeWithTag("section_tomorrow").assertIsDisplayed()
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasText("Mehta vs. Jal Board"))
        composeRule.onNodeWithText("Mehta vs. Jal Board").assertIsDisplayed()
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasTestTag("section_upcoming"))
        composeRule.onNodeWithTag("section_upcoming").assertIsDisplayed()
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasText("Rao vs. Gupta"))
        composeRule.onNodeWithText("Rao vs. Gupta").assertIsDisplayed()

        // Scroll back to top so Overdue & Today cards are verified in hierarchy, then Tomorrow
        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasTestTag("section_overdue"))
        val overdueHeaderTop = composeRule.onNodeWithTag("section_overdue").fetchSemanticsNode().boundsInRoot.top
        val overdueCardTop = composeRule.onNodeWithText("State vs. Ajay Kumar").fetchSemanticsNode().boundsInRoot.top
        val todayHeaderTop = composeRule.onNodeWithTag("section_today").fetchSemanticsNode().boundsInRoot.top
        val todayCardTop = composeRule.onNodeWithText("Sharma vs. Verma").fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            overdueHeaderTop < overdueCardTop &&
                overdueCardTop < todayHeaderTop &&
                todayHeaderTop < todayCardTop,
        )

        composeRule.onNodeWithTag("home_case_list").performScrollToNode(hasText("Mehta vs. Jal Board"))
        val tomorrowHeaderTop = composeRule.onNodeWithTag("section_tomorrow").fetchSemanticsNode().boundsInRoot.top
        val tomorrowCardTop = composeRule.onNodeWithText("Mehta vs. Jal Board").fetchSemanticsNode().boundsInRoot.top
        assertTrue(tomorrowHeaderTop < tomorrowCardTop)

        // Search by title
        composeRule.onNodeWithTag("search_field").performTextInput("Jal Board")
        composeRule.onNodeWithText("Mehta vs. Jal Board").assertIsDisplayed()
        composeRule.onAllNodesWithText("Sharma vs. Verma").assertCountEquals(0)

        // Search by client name
        composeRule.onNodeWithTag("clear_search_button").performClick()
        composeRule.onNodeWithTag("search_field").performTextInput("Rajesh")
        composeRule.onNodeWithText("Sharma vs. Verma").assertIsDisplayed()
        composeRule.onAllNodesWithText("Mehta vs. Jal Board").assertCountEquals(0)

        // Search by case number
        composeRule.onNodeWithTag("clear_search_button").performClick()
        composeRule.onNodeWithTag("search_field").performTextInput("FAO/88")
        composeRule.onNodeWithText("Rao vs. Gupta").assertIsDisplayed()
        composeRule.onAllNodesWithText("State vs. Ajay Kumar").assertCountEquals(0)

        // Empty search result & clear search button
        composeRule.onNodeWithTag("clear_search_button").performClick()
        composeRule.onNodeWithTag("search_field").performTextInput("Nonexistent Query")
        composeRule.onNodeWithText("No matching cases").assertIsDisplayed()
        composeRule.onNodeWithText("Clear search").performClick()
        composeRule.onNodeWithText("State vs. Ajay Kumar").assertIsDisplayed()

        // Tap a card from Home to open detail
        composeRule.onNodeWithText("Sharma vs. Verma").performClick()
        composeRule.onNodeWithText("District Court, Saket").assertIsDisplayed()
    }

    @Test
    fun emptyHomeHasSingleAddCaseButtonAndAddedCaseLandsInTomorrowGroup() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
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
                composeRule.onNodeWithText("No cases saved yet").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onAllNodesWithText("Add case").assertCountEquals(1)

        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.onNodeWithTag("field_title").performTextInput("Kapoor vs. State")
        composeRule.onNodeWithTag("field_court").performTextInput("Saket Court")
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_case_number").performScrollTo().performTextInput("CR/99/2026")
        composeRule.onNodeWithTag("field_client_name").performScrollTo().performTextInput("Vikram Kapoor")
        composeRule.onNodeWithTag("save_case_button").performClick()

        // Wait for async Room save + NavHost pop transition to settle before asserting display
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("section_tomorrow").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithText("Kapoor vs. State").performScrollTo().assertIsDisplayed()
    }
}
