package com.casediary.app.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class Phase8AccessibilityTest {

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
    private val dbFile: File = context.getDatabasePath("casediary-phase8-ui-test.db")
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
    fun headingsLabelsAndContentDescriptionsAreCompleteAcrossScreens() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        val savedId = runBlocking {
            val id = repository.saveCase(
                LegalCase(
                    title = "Sharma vs. Verma",
                    caseNumber = "WP(C)/218/2026",
                    cnr = "DLST010012342026",
                    court = "District Court, Saket",
                    clientName = "Rajesh Sharma",
                    phone = "+919810012345",
                    nextDate = LocalDate.of(2026, 12, 30),
                ),
            )
            repository.recordHearingUpdate(id, "Notice issued", LocalDate.of(2026, 12, 31))
            id
        }

        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = repository,
            customNotificationsAllowed = { true },
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = container)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Sharma vs. Verma").fetchSemanticsNodes().isNotEmpty()
        }

        // Home headings, unmerged count contentDescription (TalkBack-safe), & accessible court/client description
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("CaseDiary").fetchSemanticsNode().config)
        val tomorrowHeaderUnmerged = composeRule
            .onNodeWithTag("section_tomorrow", useUnmergedTree = true)
            .fetchSemanticsNode()
        assertTrue(SemanticsProperties.Heading in tomorrowHeaderUnmerged.config)
        assertFalse(SemanticsProperties.ContentDescription in tomorrowHeaderUnmerged.config)
        val countChildDescriptions = tomorrowHeaderUnmerged.children.flatMap { child ->
            child.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
        }
        assertTrue(countChildDescriptions.contains("1 case"))

        val cardNode = composeRule.onNodeWithTag("case_card_$savedId").fetchSemanticsNode()
        val spokenDescriptions = cardNode.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
        val spokenTexts = cardNode.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }
        val combinedCardSpeech = (spokenDescriptions + spokenTexts).joinToString(" ")
        assertTrue(combinedCardSpeech.contains("Court: District Court, Saket, Client: Rajesh Sharma"))
        assertFalse(spokenDescriptions.any { it.contains("•") })

        assertEveryClickableNodeHasLabel()

        // Settings headings & clickable labels
        composeRule.onNodeWithTag("settings_button").performClick()
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Settings").fetchSemanticsNode().config)
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Language").fetchSemanticsNode().config)
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Reminders").fetchSemanticsNode().config)
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Data and privacy").fetchSemanticsNode().config)
        assertEveryClickableNodeHasLabel()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Add Case heading, next-hearing click label & More details toggle click label
        composeRule.onNodeWithTag("add_case_fab").performClick()
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Add case").fetchSemanticsNode().config)
        val formDateNode = composeRule.onNodeWithTag("field_next_date").performScrollTo().fetchSemanticsNode()
        assertEquals("Choose next hearing date", formDateNode.config[SemanticsActions.OnClick].label)
        val moreDetailsNode = composeRule.onNodeWithTag("more_details_toggle").performScrollTo().fetchSemanticsNode()
        assertEquals("Show more details", moreDetailsNode.config[SemanticsActions.OnClick].label)
        assertEveryClickableNodeHasLabel()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Closed case Edit -> date picker click label reflects "Choose last hearing date"
        runBlocking { repository.closeCase(savedId, "Disposed") }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("case_card_$savedId").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("edit_case_button"))
        composeRule.onNodeWithTag("edit_case_button").performClick()
        val closedFormDateNode = composeRule.onNodeWithTag("field_next_date").performScrollTo().fetchSemanticsNode()
        assertEquals("Choose last hearing date", closedFormDateNode.config[SemanticsActions.OnClick].label)
        composeRule.onNodeWithContentDescription("Back").performClick()
        runBlocking { repository.reopenCase(savedId, LocalDate.of(2026, 12, 31)) }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("reopen_case_button").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()

        // Case Detail heading & Record Hearing heading
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Case details").fetchSemanticsNode().config)
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("hearing_history_section"))
        assertEveryClickableNodeHasLabel()

        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Record hearing").fetchSemanticsNode().config)
        val hearingDateNode = composeRule.onNodeWithTag("field_hearing_next_date").performScrollTo().fetchSemanticsNode()
        assertEquals("Choose next hearing date", hearingDateNode.config[SemanticsActions.OnClick].label)
        assertEveryClickableNodeHasLabel()
    }

    @Test
    fun largestFontScale200RendersAllScreensWithinBoundsWithoutVisualOverflow() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        val savedId = runBlocking {
            val id = repository.saveCase(
                LegalCase(
                    title = "Maheshwari Trading Co. vs. Union of India",
                    caseNumber = "WP(C)/12345/2026",
                    cnr = "DLHC010099882026",
                    court = "High Court of Delhi",
                    clientName = "Ananya Maheshwari",
                    phone = "+919810012345",
                    nextDate = LocalDate.of(2026, 12, 28),
                    notes = "Arguments on maintainability",
                ),
            )
            repository.recordHearingUpdate(id, "Interim relief extended", LocalDate.of(2026, 12, 31))
            id
        }

        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = repository,
            customNotificationsAllowed = { true },
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f),
            ) {
                CaseDiaryTheme(darkTheme = true) {
                    CaseDiaryApp(appContainer = container)
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Maheshwari Trading Co. vs. Union of India").fetchSemanticsNodes().isNotEmpty()
        }
        assertAllUnmergedTextFitsCleanly()

        // Settings Appearance palettes, Practice Profile picker dialog, & Delete All at 2.0x font scale
        composeRule.onNodeWithTag("settings_button").performClick()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithTag("palette_option_modern_corporate").performScrollTo().assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithTag("settings_practice_picker_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("practice_picker_dialog").assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithTag("practice_picker_close").performClick()
        composeRule.onNodeWithTag("delete_all_data_button").performScrollTo().assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Add Case & DatePickerDialog at 2.0x font scale (both collapsed and expanded More details)
        composeRule.onNodeWithTag("add_case_fab").performClick()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithTag("field_next_date").performScrollTo().performClick()
        composeRule.onNodeWithTag("date_picker_confirm").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_case_button").assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Open Case Detail (scroll all sections + stacked Edit/Delete) at 2.0x
        composeRule.onNodeWithTag("case_card_$savedId").performClick()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("edit_case_button"))
        composeRule.onNodeWithTag("edit_case_button").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("delete_case_button"))
        composeRule.onNodeWithTag("delete_case_button").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("Interim relief extended"))
        composeRule.onNodeWithText("Interim relief extended").assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("prep_checklist_section"))
        composeRule.onNodeWithTag("prep_checklist_section").assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()

        // Record Hearing at 2.0x font scale
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Close case dialog + Closed status badge FlowRow at 2.0x
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("mark_closed_button"))
        composeRule.onNodeWithTag("mark_closed_button").performClick()
        composeRule.onNodeWithTag("confirm_close_case_button").assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()
        composeRule.onNodeWithTag("confirm_close_case_button").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("closed_status_badge"))
        composeRule.onNodeWithTag("closed_status_badge").assertIsDisplayed()
        assertAllUnmergedTextFitsCleanly()
    }

    @Test
    fun externalKeyboardTabNavigatesAcrossMultilineFieldsDialogsAndControls() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        val savedId = runBlocking {
            repository.saveCase(
                LegalCase(
                    title = "Verma vs. Kapoor",
                    caseNumber = "CS/44/2026",
                    court = "Tis Hazari Courts",
                    clientName = "Neha Verma",
                    nextDate = LocalDate.of(2026, 12, 31),
                ),
            )
        }

        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = repository,
            customNotificationsAllowed = { true },
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = container)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Verma vs. Kapoor").fetchSemanticsNodes().isNotEmpty()
        }

        // CaseForm: plain Tab moves focus from expanded Notes to fixed Save case without inserting '\t'; Shift+Tab returns; Alt+Tab stays ignored
        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_notes").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_notes").performTextInput("Bring affidavit")
        composeRule.onNodeWithTag("field_notes").performKeyInput {
            pressKey(Key.Tab)
        }
        composeRule.onNodeWithTag("save_case_button").assertIsFocused()
        composeRule.onNodeWithTag("field_notes").assertTextContains("Bring affidavit")

        composeRule.onNodeWithTag("save_case_button").performKeyInput {
            withKeyDown(Key.ShiftLeft) {
                pressKey(Key.Tab)
            }
        }
        composeRule.onNodeWithTag("field_notes").assertIsFocused()

        composeRule.onNodeWithTag("field_notes").performKeyInput {
            withKeyDown(Key.AltLeft) {
                pressKey(Key.Tab)
            }
        }
        composeRule.onNodeWithTag("field_notes").assertIsFocused()
        composeRule.onNodeWithTag("save_case_button").assertIsNotFocused()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // RecordHearing: multiline What happened * -> Tab -> Next hearing date -> Tab -> Save hearing -> Enter
        composeRule.onNodeWithTag("case_card_$savedId").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()

        composeRule.onNodeWithTag("field_hearing_summary").performClick()
        composeRule.onNodeWithTag("field_hearing_summary").performTextInput("Issues framed")
        composeRule.onNodeWithTag("field_hearing_summary").performKeyInput {
            pressKey(Key.Tab)
        }
        composeRule.onNodeWithTag("field_hearing_next_date").assertIsFocused()
        composeRule.onNodeWithTag("field_hearing_next_date").performKeyInput {
            pressKey(Key.Tab)
        }
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().assertIsFocused()
        composeRule.onNodeWithTag("save_hearing_button").performKeyInput {
            pressKey(Key.Enter)
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Issues framed").fetchSemanticsNodes().isNotEmpty()
        }

        // CaseDetail Close Dialog: Tab from multiline field_closing_note must reach dialog buttons (separate Dialog window)
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("mark_closed_button"))
        composeRule.onNodeWithTag("mark_closed_button").performClick()
        composeRule.onNodeWithTag("field_closing_note").performClick()
        composeRule.onNodeWithTag("field_closing_note").performTextInput("Disposed on merits")
        composeRule.onNodeWithTag("field_closing_note").performKeyInput {
            pressKey(Key.Tab)
        }
        composeRule.onNodeWithTag("field_closing_note").assertIsNotFocused()
        composeRule.onNodeWithTag("field_closing_note").assertTextContains("Disposed on merits")
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_close_case_button").assertIsDisplayed()
        // Focus is on one of the dialog action buttons (not trapped in dialog background/input)
        val hasFocusedDialogAction = composeRule.onAllNodes(isFocused()).fetchSemanticsNodes().any { node ->
            val texts = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }
            "Cancel" in texts || "Close case" in texts
        }
        assertTrue("Expected Tab to focus a Close dialog action button", hasFocusedDialogAction)

        composeRule.onNodeWithTag("confirm_close_case_button").performKeyInput {
            pressKey(Key.Escape)
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("confirm_close_case_button").fetchSemanticsNodes().isEmpty()
        }
    }

    private fun assertEveryClickableNodeHasLabel() {
        val clickableNodes = composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        clickableNodes.forEach { node ->
            val hasText = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }
                .any { it.text.isNotBlank() }
            val hasDesc = node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
                .any { it.isNotBlank() }
            val hasEditable = SemanticsProperties.EditableText in node.config
            assertTrue(
                "Clickable node lacks accessible label/text: ${node.config}",
                hasText || hasDesc || hasEditable,
            )
        }
    }

    private fun assertAllUnmergedTextFitsCleanly() {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach { rootNode ->
            val rootBounds = rootNode.boundsInRoot
            fun walk(node: SemanticsNode) {
                val texts = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }
                if (texts.isNotEmpty() && SemanticsProperties.EditableText !in node.config) {
                    val b = node.boundsInRoot
                    if (b.height > 0f && b.width > 0f && b.top < rootBounds.bottom && b.bottom > rootBounds.top) {
                        assertTrue(
                            "Unmerged text '${texts.joinToString { it.text }}' overflows horizontal bounds: $b vs $rootBounds",
                            b.left >= rootBounds.left - 1f && b.right <= rootBounds.right + 1f,
                        )
                        val parentBounds = node.parent?.boundsInRoot
                        if (parentBounds != null && parentBounds.width > 0f) {
                            assertTrue(
                                "Unmerged text '${texts.joinToString { it.text }}' exceeds parent bounds: $b vs $parentBounds",
                                b.left >= parentBounds.left - 1f && b.right <= parentBounds.right + 1f,
                            )
                        }
                        val layoutResults = mutableListOf<TextLayoutResult>()
                        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layoutResults)
                        layoutResults.forEach { layout ->
                            val hasTrueOverflow = layout.multiParagraph.didExceedMaxLines ||
                                layout.didOverflowHeight ||
                                (0 until layout.lineCount).any { line ->
                                    layout.isLineEllipsized(line) ||
                                        (layout.getLineRight(line) - layout.getLineLeft(line)) > layout.size.width + 1f
                                }
                            assertFalse(
                                "Text '${texts.joinToString { it.text }}' has visual overflow/ellipsis at 2.0x scale " +
                                    "(didExceedMaxLines=${layout.multiParagraph.didExceedMaxLines}, " +
                                    "hOverflow=${layout.didOverflowHeight}, size=${layout.size}, " +
                                    "para=${layout.multiParagraph.width}x${layout.multiParagraph.height}, " +
                                    "lines=${layout.lineCount}, bounds=$b)",
                                hasTrueOverflow,
                            )
                        }
                    }
                }
                node.children.forEach(::walk)
            }
            walk(rootNode)
        }
    }
}
