package com.casediary.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.data.db.CaseDiaryDatabase
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.di.AppContainer
import com.casediary.app.reminders.ReminderScheduler
import com.casediary.app.reminders.SharedPreferencesReminderPreferences
import com.casediary.app.ui.theme.CaseDiaryTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class Phase10ReleaseReadinessTest {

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
    private val dbFile: File = context.getDatabasePath("casediary-phase10-e2e.db")
    private var openDb: CaseDiaryDatabase? = null

    @After
    fun tearDown() {
        openDb?.close()
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
        SharedPreferencesReminderPreferences(context).clearAll()
        resetAppLocaleToDefaultForTests(context)
    }

    @Test
    fun endToEndAddEditReminderRestartAcrossMonthEndMidnightAndDeleteWithConfirmation() {
        dbFile.delete()
        SharedPreferencesReminderPreferences(context).clearAll()
        val istZone = ZoneId.of("Asia/Kolkata")
        val beforeMidnightInstant = ZonedDateTime.of(2027, 1, 31, 23, 59, 50, 0, istZone).toInstant()
        val afterMidnightInstant = ZonedDateTime.of(2027, 2, 1, 0, 0, 10, 0, istZone).toInstant()

        var scheduleCalls = 0
        val fakeScheduler = object : ReminderScheduler {
            override fun scheduleDailyReminder() { scheduleCalls++ }
            override fun scheduleNextDailyReminder() = Unit
            override fun ensureDailyReminderScheduled() { scheduleCalls++ }
            override fun cancelDailyReminder() = Unit
        }

        fun buildContainer(clock: Clock): Pair<CaseDiaryDatabase, AppContainer> {
            val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
            openDb = db
            val container = AppContainer(
                context = context,
                clock = clock,
                customCaseRepository = OfflineCaseRepository(db.caseDao(), clock),
                customReminderPreferences = SharedPreferencesReminderPreferences(context),
                customReminderScheduler = fakeScheduler,
                customNotificationsAllowed = { true },
            )
            return db to container
        }

        val (db1, container1) = buildContainer(Clock.fixed(beforeMidnightInstant, istZone))
        var activeContainer by mutableStateOf(container1)

        composeRule.setContent {
            CaseDiaryTheme {
                key(activeContainer) {
                    CaseDiaryApp(
                        appContainer = activeContainer,
                        onRequestNotificationPermission = { onResult -> onResult(true) },
                    )
                }
            }
        }

        // 1. Add case before midnight on 31 Jan 2027 -> default nextDate is month-end tomorrow (01 Feb 2027)
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Add case").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.onNodeWithTag("field_title").performTextInput("Kulkarni vs. Deshmukh")
        composeRule.onNodeWithTag("field_court").performTextInput("City Civil Court")
        composeRule.onNodeWithTag("field_next_date").performScrollTo()
        composeRule.onNodeWithText("01 Feb 2027").assertIsDisplayed()
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_case_number").performScrollTo().performTextInput("CS/31/2027")
        composeRule.onNodeWithTag("field_client_name").performScrollTo().performTextInput("Asha Kulkarni")
        composeRule.onNodeWithTag("save_case_button").performClick()

        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Kulkarni vs. Deshmukh").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("section_tomorrow").assertIsDisplayed()
        val caseId = runBlocking { activeContainer.caseRepository.getActiveCasesForDate(java.time.LocalDate.of(2027, 2, 1)).single().id }

        // 2. Edit the case
        composeRule.onNodeWithTag("case_card_$caseId").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("edit_case_button"))
        composeRule.onNodeWithTag("edit_case_button").performClick()
        composeRule.onNodeWithTag("field_title").performTextReplacement("Kulkarni vs. Deshmukh (Part-Heard)")
        composeRule.onNodeWithTag("save_case_button").performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Kulkarni vs. Deshmukh (Part-Heard)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").performClick()

        // 3. Turn ON daily reminder
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("daily_reminder_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("daily_reminder_switch").assertIsOn()
        assertEquals(1, scheduleCalls)
        composeRule.onNodeWithContentDescription("Back").performClick()

        // 4. Simulate cold app restart across midnight & month-end (31 Jan -> 01 Feb 2027)
        val (_, container2) = buildContainer(Clock.fixed(afterMidnightInstant, istZone))
        composeRule.runOnUiThread {
            activeContainer = container2
        }
        composeRule.waitForIdle()
        db1.close()

        // Case shifts automatically from Tomorrow -> Today, and reminder stays ON after restart
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Today").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("section_today").assertIsDisplayed()
        composeRule.onNodeWithText("Kulkarni vs. Deshmukh (Part-Heard)").assertIsDisplayed()
        assertTrue(SharedPreferencesReminderPreferences(context).isDailyReminderEnabled())

        // 5. Delete with confirmation dialog -> removes case cleanly
        composeRule.onNodeWithTag("case_card_$caseId").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("delete_case_button"))
        composeRule.onNodeWithTag("delete_case_button").performClick()
        composeRule.onNodeWithTag("confirm_delete_button").assertIsDisplayed().performClick()

        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("No cases saved yet").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
