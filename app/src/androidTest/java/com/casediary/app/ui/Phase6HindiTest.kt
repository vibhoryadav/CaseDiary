package com.casediary.app.ui

import android.content.pm.PackageManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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
import com.casediary.app.util.DateFormatters
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class Phase6HindiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: CaseDiaryApplication
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun resetAppStateBeforeTest() {
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @After
    fun cleanUpAfterTest() {
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @Test
    fun switchToHindiAppliesAcrossAllScreensWithoutMixingLanguagesOrClippingAndSwitchesBack() {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Add case").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Settings in English and switch to Hindi
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Language").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("language_option_hindi").performScrollTo().performClick()

        // MainActivity recreates cleanly in Hindi
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("सेटिंग्स").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("भाषा").assertIsDisplayed()
        composeRule.onNodeWithText("हिन्दी").assertIsDisplayed()
        composeRule.onNodeWithText("रिमाइंडर").assertIsDisplayed()
        composeRule.onNodeWithText("डेटा और गोपनीयता").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("सभी डेटा हटाएं").performScrollTo().assertIsDisplayed()
        // Zero mixed English settings labels remain
        assertTrue(composeRule.onAllNodesWithText("Language").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Reminders").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Delete all data").fetchSemanticsNodes().isEmpty())

        // Navigate back to Hindi Home screen
        composeRule.onNodeWithContentDescription("वापस").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("मुकदमा जोड़ें").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("अभी कोई मुकदमा सहेजा नहीं गया है").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Add case").fetchSemanticsNodes().isEmpty())

        // Add a case completely inside Hindi UI (defaults nextDate to tomorrow)
        val expectedHindiTomorrow = DateFormatters.formatDisplayDate(
            LocalDate.now(app.appContainer.clock).plusDays(1),
            Locale.forLanguageTag("hi-IN"),
        )
        composeRule.onNodeWithTag("add_case_fab").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("मुकदमे का शीर्षक *").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("field_title").performTextInput("शर्मा बनाम वर्मा")
        composeRule.onNodeWithTag("field_court").performTextInput("साकेत न्यायालय")
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_case_number").performScrollTo().performTextInput("CS/218/2026")
        composeRule.onNodeWithTag("field_client_name").performScrollTo().performTextInput("राजेश शर्मा")
        composeRule.onNodeWithTag("field_phone").performScrollTo().performTextInput("9810012345")
        composeRule.onNodeWithTag("save_case_button").performClick()

        // Verify Hindi Home section header, Hindi formatted date & zero mixed English header
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("कल").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("शर्मा बनाम वर्मा").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText(expectedHindiTomorrow, substring = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(composeRule.onAllNodesWithText("Tomorrow").fetchSemanticsNodes().isEmpty())

        // Open Case Detail in Hindi and verify localized date
        composeRule.onNodeWithText("शर्मा बनाम वर्मा").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("मुकदमे का विवरण").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(expectedHindiTomorrow).assertIsDisplayed()

        // Check WhatsApp missing draft in Hindi (includes client name + Hindi date)
        val hasWhatsApp = listOf("com.whatsapp", "com.whatsapp.w4b").any { pkg ->
            runCatching {
                app.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                true
            }.getOrDefault(false)
        }
        if (!hasWhatsApp) {
            composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("message_client_button"))
            composeRule.onNodeWithTag("message_client_button").performClick()
            composeRule.onNodeWithText("व्हाट्सएप इंस्टॉल नहीं है").assertIsDisplayed()
            val previewNode = composeRule.onNodeWithTag("whatsapp_missing_draft_preview")
                .assertIsDisplayed()
                .fetchSemanticsNode()
            val previewText = previewNode.config[SemanticsProperties.Text].joinToString("") { it.text }
            assertTrue(previewText.contains("नमस्ते राजेश शर्मा"))
            assertTrue(previewText.contains(expectedHindiTomorrow))
            composeRule.onNodeWithTag("dismiss_whatsapp_missing_button").performClick()
        }

        // Record a hearing in Hindi (validate blank first, then save)
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("record_hearing_button"))
        composeRule.onNodeWithTag("record_hearing_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("सुनवाई में क्या हुआ *").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()
        composeRule.onNodeWithText("कृपया इस सुनवाई में क्या हुआ, यह दर्ज करें।").assertIsDisplayed()

        composeRule.onNodeWithTag("field_hearing_summary").performTextInput("गवाह का बयान दर्ज")
        composeRule.onNodeWithTag("save_hearing_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("गवाह का बयान दर्ज").fetchSemanticsNodes().isNotEmpty()
        }

        // Close case with blank closing note -> shows localized Hindi default summary (not English)
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("mark_closed_button"))
        composeRule.onNodeWithTag("mark_closed_button").performClick()
        composeRule.onNodeWithTag("confirm_close_case_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("मुकदमा बंद किया गया").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("Case marked closed").fetchSemanticsNodes().isEmpty())

        // Go back to Home (sees "बंद"), open Settings, test "सभी डेटा हटाएं" preserves Hindi
        composeRule.onNodeWithContentDescription("वापस").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("बंद").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("अंग्रेज़ी").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("delete_all_data_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_delete_all_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("सेटिंग्स").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("अंग्रेज़ी").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate back to Home -> empty state is still completely in Hindi
        composeRule.onNodeWithContentDescription("वापस").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("अभी कोई मुकदमा सहेजा नहीं गया है").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("No cases saved yet").fetchSemanticsNodes().isEmpty())

        // Open Settings again and switch back to English ("अंग्रेज़ी")
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("अंग्रेज़ी").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("language_option_english").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Language").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("No cases saved yet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Add case").assertIsDisplayed()
    }
}
