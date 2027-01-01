package com.casediary.app.ui

import android.content.Context
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasAnyAncestor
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
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.data.db.CaseDiaryDatabase
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.di.AppContainer
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.ui.theme.CaseDiaryFontFamily
import com.casediary.app.ui.theme.CaseDiaryTheme
import com.casediary.app.ui.theme.CaseDiaryTypography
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
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class Phase7DesignAndMotionTest {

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
    private val dbFile: File = context.getDatabasePath("casediary-phase7-ui-test.db")
    private var openDb: CaseDiaryDatabase? = null

    @After
    fun tearDown() {
        openDb?.close()
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
        resetAppLocaleToDefaultForTests(context)
    }

    @Test
    fun allScreensEnforce48dpTouchTargetsAndInlineFeedbackBehavesCleanly() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        val savedId = runBlocking {
            repository.saveCase(
                LegalCase(
                    title = "Mehta vs. State",
                    caseNumber = "WP/101/2026",
                    court = "High Court of Delhi",
                    clientName = "Arjun Mehta",
                    phone = "+919810012345",
                    nextDate = LocalDate.of(2026, 12, 30),
                ),
            )
        }

        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = repository,
            customNotificationsAllowed = { false },
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(
                    appContainer = container,
                    onRequestNotificationPermission = { onResult -> onResult(false) },
                )
            }
        }

        // Home screen touch targets >= 48dp (including search clear icon)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Mehta vs. State").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("add_case_fab")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("case_card_$savedId")
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("search_field").performTextInput("Mehta")
        composeRule.onNodeWithTag("clear_search_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Check Settings touch targets (including open_notification_settings_button & AlertDialog buttons)
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithContentDescription("Back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("language_option_english").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("language_option_hindi").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("daily_reminder_switch")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("open_notification_settings_button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("delete_all_data_button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("confirm_delete_all_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("cancel_delete_all_button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Open Add Case screen and verify touch targets including DatePickerDialog buttons
        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.onNodeWithContentDescription("Back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("field_next_date")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("date_picker_confirm").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Cancel")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("save_case_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Open Case Detail -> verify touch targets -> Record hearing
        composeRule.onNodeWithTag("case_card_$savedId").performClick()
        listOf(
            "record_hearing_button",
            "message_client_button",
            "mark_closed_button",
            "edit_case_button",
            "delete_case_button",
        ).forEach { tag ->
            composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp)
        }

        // Delete dialog button touch targets
        composeRule.onNodeWithTag("delete_case_button").performClick()
        composeRule.onNodeWithTag("confirm_delete_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("cancel_delete_button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Record Hearing screen -> date picker -> save hearing
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()
        composeRule.onNodeWithTag("field_hearing_next_date")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("hearing_date_picker_confirm").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Cancel")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("field_hearing_summary").performTextInput("Matter listed for orders")
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()

        // Inline confirmation feedback appears with polite liveRegion semantics on its text node
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("hearing_saved_feedback").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("hearing_saved_feedback").assertIsDisplayed()
        val feedbackTextNode = composeRule
            .onNode(hasText("Hearing update saved.") and hasAnyAncestor(hasTestTag("hearing_saved_feedback")))
            .assertIsDisplayed()
            .fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, feedbackTextNode.config[SemanticsProperties.LiveRegion])

        // Navigating to Edit and backing out without saving must NOT replay stale confirmation banner
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("edit_case_button"))
        composeRule.onNodeWithTag("edit_case_button").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("hearing_saved_feedback").fetchSemanticsNodes().isEmpty())

        // Recording another hearing displays the banner again and auto-dismisses smoothly
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()
        composeRule.onNodeWithTag("field_hearing_summary").performTextInput("Reply arguments heard")
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("hearing_saved_feedback").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("hearing_saved_feedback").fetchSemanticsNodes().isEmpty()
        }

        // Verify reopen_case_button >= 48dp on closed case
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("mark_closed_button"))
        composeRule.onNodeWithTag("mark_closed_button").performClick()
        composeRule.onNodeWithTag("confirm_close_case_button").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("reopen_case_button"))
        composeRule.onNodeWithTag("reopen_case_button").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun darkThemeUsesSingleLicensedFontFamilyAcrossAll15TypographyRolesAndRendersHindiCleanly() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        runBlocking {
            repository.saveCase(
                LegalCase(
                    title = "शर्मा बनाम वर्मा",
                    caseNumber = "CS/218/2026",
                    court = "साकेत न्यायालय",
                    clientName = "राजेश शर्मा",
                    nextDate = LocalDate.of(2026, 12, 30),
                ),
            )
        }

        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = repository,
        )

        listOf(
            CaseDiaryTypography.displayLarge,
            CaseDiaryTypography.displayMedium,
            CaseDiaryTypography.displaySmall,
            CaseDiaryTypography.headlineLarge,
            CaseDiaryTypography.headlineMedium,
            CaseDiaryTypography.headlineSmall,
            CaseDiaryTypography.titleLarge,
            CaseDiaryTypography.titleMedium,
            CaseDiaryTypography.titleSmall,
            CaseDiaryTypography.bodyLarge,
            CaseDiaryTypography.bodyMedium,
            CaseDiaryTypography.bodySmall,
            CaseDiaryTypography.labelLarge,
            CaseDiaryTypography.labelMedium,
            CaseDiaryTypography.labelSmall,
        ).forEach { style ->
            assertEquals(CaseDiaryFontFamily, style.fontFamily)
        }

        composeRule.setContent {
            CaseDiaryTheme(darkTheme = true) {
                CaseDiaryApp(appContainer = container)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("शर्मा बनाम वर्मा").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("शर्मा बनाम वर्मा").assertIsDisplayed()
        composeRule.onNodeWithText("CS/218/2026").assertIsDisplayed()
    }
}
