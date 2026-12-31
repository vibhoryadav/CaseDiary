package com.casediary.app.ui

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.casediary.app.CaseDiaryApplication
import com.casediary.app.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.BufferedReader
import java.io.InputStreamReader

@RunWith(AndroidJUnit4::class)
class Phase9LegalAndHonestyTest {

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
        }
    }

    @After
    fun tearDown() {
        runShell("settings put system font_scale $originalFontScale")
        runShell("cmd uimode night no")
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
    }

    @Test
    fun privacyPolicyTermsAndLicensesOpenOfflineAndMatchAppBehaviorInEnglishAndHindi() {
        val packageInfo = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val requestedPermissions = packageInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(requestedPermissions.contains(Manifest.permission.INTERNET))
        assertEquals(0, packageInfo.applicationInfo!!.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Add case").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Settings and verify Legal and about links meet 48dp touch target
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Language").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("privacy_policy_link").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_policy_link").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("terms_of_use_link").performScrollTo().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("licenses_link").performScrollTo().assertHeightIsAtLeast(48.dp)

        // Open Privacy Policy offline in English
        composeRule.onNodeWithTag("privacy_policy_link").performScrollTo().performClick()
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Privacy Policy").fetchSemanticsNode().config)
        composeRule.onNodeWithText("Draft notice (lawyer review required)").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_policy_list").performScrollToNode(hasText("1. Publisher, contact, and 18+ eligibility"))
        composeRule.onAllNodesWithText("vibhor72008@gmail.com", substring = true).onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("Vibhor Yadav", substring = true).onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("India", substring = true).onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("18+", substring = true).onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_policy_list").performScrollToNode(hasText("3. Offline operation and device-level protections"))
        composeRule.onNodeWithText("INTERNET", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_policy_list").performScrollToNode(hasText("5. Deleting your records and contact"))
        composeRule.onNodeWithText("Delete all data", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Open Terms of Use offline in English
        composeRule.onNodeWithTag("terms_of_use_link").performScrollTo().performClick()
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Terms of Use").fetchSemanticsNode().config)
        composeRule.onNodeWithText("Draft notice (lawyer review required)").assertIsDisplayed()
        composeRule.onNodeWithTag("terms_of_use_list").performScrollToNode(hasText("2. Manually typed dates must be verified with the court record"))
        composeRule.onNodeWithText("official court record", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("terms_of_use_list").performScrollToNode(hasText("5. Backups, disclaimer, and governing law"))
        composeRule.onAllNodesWithText("vibhor72008@gmail.com", substring = true).onFirst().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Open Third-party libraries and licences offline
        composeRule.onNodeWithTag("licenses_link").performScrollTo().performClick()
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Licences").fetchSemanticsNode().config)
        assertTrue(SemanticsProperties.Heading in composeRule.onNodeWithText("Third-party libraries and licences").fetchSemanticsNode().config)
        composeRule.onNodeWithTag("licenses_list").performScrollToNode(hasText("Hind Font Family (Regular, Medium, SemiBold)"))
        composeRule.onNodeWithText("SIL Open Font License, Version 1.1", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("licenses_list").performScrollToNode(hasText("AndroidX Jetpack Compose & Material 3"))
        composeRule.onNodeWithTag("licenses_list").performScrollToNode(hasText("AndroidX Room & SQLite"))
        composeRule.onNodeWithTag("licenses_list").performScrollToNode(hasText("AndroidX WorkManager"))
        composeRule.onNodeWithTag("licenses_list").performScrollToNode(hasText("Hind Font (SIL Open Font License 1.1)"))
        composeRule.onNodeWithText("Copyright (c) 2014, Indian Type Foundry", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Switch to Hindi (MainActivity recreates cleanly) and verify all 3 screens translate
        composeRule.onNodeWithTag("language_option_hindi").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("सेटिंग्स").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("privacy_policy_link").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("गोपनीयता नीति").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("मसौदा सूचना (वकील समीक्षा आवश्यक)").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_policy_list").performScrollToNode(hasText("1. प्रकाशक, संपर्क और 18+ पात्रता"))
        composeRule.onAllNodesWithText("vibhor72008@gmail.com", substring = true).onFirst().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("वापस").performClick()

        composeRule.onNodeWithTag("terms_of_use_link").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("उपयोग की शर्तें").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("मसौदा सूचना (वकील समीक्षा आवश्यक)").assertIsDisplayed()
        composeRule.onNodeWithTag("terms_of_use_list").performScrollToNode(hasText("2. टाइप की गई तारीखों को न्यायालय के रिकॉर्ड से सत्यापित करना आवश्यक है"))
        composeRule.onNodeWithContentDescription("वापस").performClick()

        composeRule.onNodeWithTag("licenses_link").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("तृतीय-पक्ष लाइब्रेरी और लाइसेंस").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("लाइसेंस").assertIsDisplayed()
        composeRule.onNodeWithTag("licenses_list").performScrollToNode(hasText("Hind फ़ॉन्ट (SIL Open Font License 1.1)"))
    }

    @Test
    fun legalAndLicenseScreensRenderWithoutOverflowAt200FontScaleDarkModeInEnglishAndHindi() {
        runShell("cmd uimode night yes")
        runShell("settings put system font_scale 2.0")

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Add case").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Language").fetchSemanticsNodes().isNotEmpty()
        }
        assertUnmergedTextFits()

        composeRule.onNodeWithTag("privacy_policy_link").performScrollTo().performClick()
        assertUnmergedTextFits()
        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithTag("terms_of_use_link").performScrollTo().performClick()
        assertUnmergedTextFits()
        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithTag("licenses_link").performScrollTo().performClick()
        assertUnmergedTextFits()
        composeRule.onNodeWithTag("licenses_list").performScrollToNode(hasText("AndroidX WorkManager"))
        assertUnmergedTextFits()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Switch to Hindi at 2.0x Dark Mode and check all 3 screens fit without cutoff
        composeRule.onNodeWithTag("language_option_hindi").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("सेटिंग्स").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("privacy_policy_link").performScrollTo().performClick()
        assertUnmergedTextFits()
        composeRule.onNodeWithContentDescription("वापस").performClick()

        composeRule.onNodeWithTag("terms_of_use_link").performScrollTo().performClick()
        assertUnmergedTextFits()
        composeRule.onNodeWithContentDescription("वापस").performClick()

        composeRule.onNodeWithTag("licenses_link").performScrollTo().performClick()
        assertUnmergedTextFits()
    }

    private fun assertUnmergedTextFits() {
        composeRule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach { rootNode ->
            val rootBounds = rootNode.boundsInRoot
            fun walk(node: SemanticsNode) {
                val texts = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }
                if (texts.isNotEmpty() && SemanticsProperties.EditableText !in node.config) {
                    val b = node.boundsInRoot
                    if (b.height > 0f && b.width > 0f && b.top < rootBounds.bottom && b.bottom > rootBounds.top) {
                        assertTrue(
                            "Text '${texts.joinToString { it.text }}' overflows bounds: $b vs $rootBounds",
                            b.left >= rootBounds.left - 1f && b.right <= rootBounds.right + 1f,
                        )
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
                                "Text '${texts.joinToString { it.text }}' visually overflows at 2.0x scale",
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
