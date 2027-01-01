package com.casediary.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.data.db.CaseDiaryDatabase
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.di.AppContainer
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.ui.theme.CaseDiaryTheme
import com.casediary.app.util.InputLimits
import kotlinx.coroutines.flow.first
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

@RunWith(AndroidJUnit4::class)
class Phase4SafetyAndPrivacyTest {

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
    private val dbFile: File = context.getDatabasePath("casediary-phase4-ui-test.db")
    private var openDb: CaseDiaryDatabase? = null

    @After
    fun tearDown() {
        openDb?.close()
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
    }

    @Test
    fun appManifestRequestsNoInternetAndDisablesCloudBackup() {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_PERMISSIONS,
            )
        }
        val requestedPermissions = packageInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(
            "App must not request INTERNET permission",
            requestedPermissions.contains(Manifest.permission.INTERNET),
        )
        val allowBackup = (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        assertFalse("Cloud backup must be disabled", allowBackup)
    }

    @Test
    fun extremeUnusualInputsAndPhoneNormalizationWorkAndDeleteAllDataErasesEverything() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name)
            .addMigrations(CaseDiaryDatabase.MIGRATION_1_2, CaseDiaryDatabase.MIGRATION_2_3, CaseDiaryDatabase.MIGRATION_3_4)
            .build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)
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

        // Open Add Case and submit unusual SQL-like + overlong + invalid phone input
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("add_case_fab").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("add_case_fab").performClick()
        val longTitle = "'; DROP TABLE cases; -- " + "A".repeat(300)
        composeRule.onNodeWithTag("field_title").performTextInput(longTitle)
        composeRule.onNodeWithTag("field_court").performTextInput("High Court of Delhi")
        composeRule.onNodeWithTag("more_details_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("field_case_number").performScrollTo().performTextInput("WP(C)/100/2026")
        composeRule.onNodeWithTag("field_client_name").performScrollTo().performTextInput("Meera\u0000 Nair")
        composeRule.onNodeWithTag("field_phone").performScrollTo().performTextInput("invalid-phone")
        composeRule.onNodeWithTag("save_case_button").performClick()

        composeRule.onNodeWithText("Enter a valid phone number (e.g. +1 415 555 0100 or 9810012345).")
            .performScrollTo()
            .assertIsDisplayed()

        // Replace with common Indian format with leading 0 and spaces -> saves canonical +91 format
        composeRule.onNodeWithTag("field_phone").performScrollTo().performTextReplacement("098100 12345")
        composeRule.onNodeWithTag("save_case_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking { repository.observeCasesSortedByDate().first().size == 1 }
        }
        val savedCases = runBlocking { repository.observeCasesSortedByDate().first() }
        assertEquals(1, savedCases.size)
        assertEquals(InputLimits.TITLE_MAX, savedCases.first().title.length)
        assertTrue(savedCases.first().title.startsWith("'; DROP TABLE cases; -- "))
        assertEquals("Meera Nair", savedCases.first().clientName)
        assertEquals("+919810012345", savedCases.first().phone)

        // Add a hearing history entry too so we verify both cases and hearings wipe
        runBlocking {
            repository.recordHearingUpdate(savedCases.first().id, "Adjourned", LocalDate.of(2027, 1, 15))
        }

        // Navigate to Settings -> Delete all data -> Cancel keeps data -> Delete all wipes everything
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("delete_all_data_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("cancel_delete_all_button").performClick()

        assertEquals(1, runBlocking { repository.observeCasesSortedByDate().first().size })

        composeRule.onNodeWithTag("delete_all_data_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_delete_all_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking { repository.observeCasesSortedByDate().first().isEmpty() }
        }
        assertTrue(runBlocking { repository.observeHearingsForCase(savedCases.first().id).first().isEmpty() })

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("No cases saved yet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No cases saved yet").assertIsDisplayed()
    }
}
