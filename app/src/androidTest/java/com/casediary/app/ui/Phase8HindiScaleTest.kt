package com.casediary.app.ui

import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.casediary.app.CaseDiaryApplication
import com.casediary.app.MainActivity
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.BufferedReader
import java.io.InputStreamReader
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class Phase8HindiScaleTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: CaseDiaryApplication
        get() = ApplicationProvider.getApplicationContext()

    private var originalFontScale: String = "1.0"

    @Before
    fun setUp() {
        originalFontScale = runShell("settings get system font_scale").trim().ifEmpty { "1.0" }
        if (originalFontScale == "null") originalFontScale = "1.0"
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
            val id = app.appContainer.caseRepository.saveCase(
                LegalCase(
                    title = "शर्मा बनाम वर्मा सिविल अपील संख्या 218",
                    caseNumber = "WP(C)/218/2026",
                    cnr = "DLST010012342026",
                    court = "साकेत जिला न्यायालय",
                    clientName = "राजेश शर्मा",
                    phone = "+919810012345",
                    nextDate = LocalDate.now(app.appContainer.clock).plusDays(1),
                    notes = "अंतिम बहस के लिए सूचीबद्ध",
                ),
            )
            app.appContainer.caseRepository.recordHearingUpdate(
                caseId = id,
                summary = "प्रतिवादी के गवाह की जिरह पूर्ण हुई",
                nextDate = LocalDate.now(app.appContainer.clock).plusDays(5),
            )
        }
        runShell("settings put system font_scale 2.0")
    }

    @After
    fun tearDown() {
        runShell("settings put system font_scale $originalFontScale")
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @Test
    fun systemLargestFontScale200InHindiRendersAllScreensCleanlyWithoutOverflow() {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("शर्मा बनाम वर्मा सिविल अपील संख्या 218").fetchSemanticsNodes().isNotEmpty()
        }

        // Settings in Hindi at 2.0x font scale
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Language").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("language_option_hindi").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("सेटिंग्स").fetchSemanticsNodes().isNotEmpty()
        }
        assertUnmergedHindiTextFits()
        composeRule.onNodeWithTag("settings_practice_picker_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("practice_picker_dialog").assertIsDisplayed()
        assertUnmergedHindiTextFits()
        composeRule.onNodeWithTag("practice_picker_close").performClick()
        composeRule.onNodeWithTag("delete_all_data_button").performScrollTo().assertIsDisplayed()
        assertUnmergedHindiTextFits()

        // Home screen in Hindi at 2.0x font scale
        composeRule.onNodeWithContentDescription("वापस").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("मुकदमा जोड़ें").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("शर्मा बनाम वर्मा सिविल अपील संख्या 218").assertIsDisplayed()
        assertUnmergedHindiTextFits()

        // Add Case screen in Hindi at 2.0x font scale (collapsed and expanded More details)
        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("मुकदमा जोड़ें").fetchSemanticsNodes().isNotEmpty()
        }
        assertUnmergedHindiTextFits()
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_case_button").assertIsDisplayed()
        assertUnmergedHindiTextFits()
        composeRule.onNodeWithContentDescription("वापस").performClick()

        // Case Detail in Hindi at 2.0x font scale scrolled through stacked Edit/Delete & Hearing History
        composeRule.onNodeWithText("शर्मा बनाम वर्मा सिविल अपील संख्या 218").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("मुकदमे का विवरण").fetchSemanticsNodes().isNotEmpty()
        }
        assertUnmergedHindiTextFits()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("edit_case_button"))
        composeRule.onNodeWithTag("edit_case_button").assertIsDisplayed()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("delete_case_button"))
        composeRule.onNodeWithTag("delete_case_button").assertIsDisplayed()
        assertUnmergedHindiTextFits()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasText("प्रतिवादी के गवाह की जिरह पूर्ण हुई"))
        composeRule.onNodeWithText("प्रतिवादी के गवाह की जिरह पूर्ण हुई").assertIsDisplayed()
        assertUnmergedHindiTextFits()

        // Record Hearing screen in Hindi at 2.0x font scale
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("सुनवाई में क्या हुआ *").fetchSemanticsNodes().isNotEmpty()
        }
        assertUnmergedHindiTextFits()
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().assertIsDisplayed()
        assertUnmergedHindiTextFits()
        composeRule.onNodeWithContentDescription("वापस").performClick()

        // Closed case title + badge FlowRow in Hindi at 2.0x
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("mark_closed_button"))
        composeRule.onNodeWithTag("mark_closed_button").performClick()
        composeRule.onNodeWithTag("confirm_close_case_button").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("closed_status_badge"))
        composeRule.onNodeWithTag("closed_status_badge").assertIsDisplayed()
        assertUnmergedHindiTextFits()

        // Switch back to English before exiting
        composeRule.onNodeWithContentDescription("वापस").performClick()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("अंग्रेज़ी").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("language_option_english").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertUnmergedHindiTextFits() {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach { rootNode ->
            val rootBounds = rootNode.boundsInRoot
            fun walk(node: SemanticsNode) {
                val texts = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }
                if (texts.isNotEmpty() && SemanticsProperties.EditableText !in node.config) {
                    val b = node.boundsInRoot
                    if (b.height > 0f && b.width > 0f && b.top < rootBounds.bottom && b.bottom > rootBounds.top) {
                        assertTrue(
                            "Hindi text '${texts.joinToString { it.text }}' overflows horizontal bounds at 2.0x: $b vs $rootBounds",
                            b.left >= rootBounds.left - 1f && b.right <= rootBounds.right + 1f,
                        )
                        val parentBounds = node.parent?.boundsInRoot
                        if (parentBounds != null && parentBounds.width > 0f) {
                            assertTrue(
                                "Hindi text '${texts.joinToString { it.text }}' exceeds parent bounds at 2.0x: $b vs $parentBounds",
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
                                "Hindi text '${texts.joinToString { it.text }}' visually overflows at 2.0x " +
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

    private fun runShell(command: String): String {
        val pfd: ParcelFileDescriptor = InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
        return BufferedReader(InputStreamReader(ParcelFileDescriptor.AutoCloseInputStream(pfd)))
            .use { it.readText() }
    }
}
