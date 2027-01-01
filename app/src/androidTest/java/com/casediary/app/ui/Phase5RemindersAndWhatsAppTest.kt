package com.casediary.app.ui

import android.app.Notification
import android.app.NotificationManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.casediary.app.data.db.CaseDiaryDatabase
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.di.AppContainer
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.reminders.ReminderNotifier
import com.casediary.app.reminders.ReminderPreferences
import com.casediary.app.reminders.ReminderScheduler
import com.casediary.app.reminders.ReminderSummaryFormatter
import com.casediary.app.reminders.SharedPreferencesReminderPreferences
import com.casediary.app.reminders.TomorrowHearingsWorker
import com.casediary.app.reminders.WorkManagerReminderScheduler
import com.casediary.app.ui.theme.CaseDiaryTheme
import com.casediary.app.util.WhatsAppHelper
import com.casediary.app.util.WhatsAppLaunchResult
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class Phase5RemindersAndWhatsAppTest {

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
    private val dbFile: File = context.getDatabasePath("casediary-phase5-ui-test.db")
    private var openDb: CaseDiaryDatabase? = null

    @After
    fun tearDown() {
        openDb?.close()
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
        WorkManager.getInstance(context).cancelUniqueWork(WorkManagerReminderScheduler.UNIQUE_WORK_NAME)
        SharedPreferencesReminderPreferences(context).clearAll()
        ReminderNotifier.cancelNotification(context)
    }

    @Test
    fun workManagerWorkerExecutionNotificationBuildingAndMissingWhatsAppCopyWork() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        val tomorrow = LocalDate.of(2026, 12, 31)
        lateinit var activeCase: LegalCase
        runBlocking {
            val activeId = repository.saveCase(
                LegalCase(
                    title = "Kapoor vs. State",
                    caseNumber = "CR/105/2026",
                    court = "Patiala House Courts",
                    clientName = "Vikram Kapoor",
                    phone = "098100 12345",
                    nextDate = tomorrow,
                    notes = "Internal advocate note only",
                ),
            )
            activeCase = repository.getCaseById(activeId)!!

            val closedId = repository.saveCase(
                LegalCase(
                    title = "Closed Appeal",
                    caseNumber = "FAO/12/2026",
                    court = "Delhi High Court",
                    clientName = "Anita Rao",
                    phone = null,
                    nextDate = tomorrow,
                ),
            )
            repository.closeCase(closedId, "Decreed")
            repository.saveCase(
                LegalCase(
                    title = "Mehta vs. MCD",
                    caseNumber = "CS/88/2026",
                    court = "Rohini Court",
                    clientName = "Sunil Mehta",
                    phone = null,
                    nextDate = LocalDate.of(2027, 1, 5),
                ),
            )
        }

        // Verify Room query for tomorrow excludes closed cases and other dates
        val tomorrowCases = runBlocking { repository.getActiveCasesForDate(tomorrow) }
        assertEquals(listOf("Kapoor vs. State"), tomorrowCases.map { it.title })

        // Verify real WorkManager creates channel eagerly, enqueues unique work, and cancels cleanly
        val scheduler = WorkManagerReminderScheduler(context, fixedClock)
        scheduler.scheduleDailyReminder()
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        assertNotNull(notificationManager?.getNotificationChannel(ReminderNotifier.CHANNEL_ID))

        val scheduledInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(WorkManagerReminderScheduler.UNIQUE_WORK_NAME)
            .get()
        assertTrue(scheduledInfos.any { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING })

        scheduler.cancelDailyReminder()
        val cancelledInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(WorkManagerReminderScheduler.UNIQUE_WORK_NAME)
            .get()
        assertTrue(cancelledInfos.all { it.state == WorkInfo.State.CANCELLED })

        // Verify TomorrowHearingsWorker runs end-to-end on UNIQUE_WORK_NAME without self-cancelling
        // and chains tomorrow's ENQUEUED work via APPEND_OR_REPLACE
        val prefs = SharedPreferencesReminderPreferences(context)
        prefs.setDailyReminderEnabled(true)
        val oneTimeRequest = OneTimeWorkRequestBuilder<TomorrowHearingsWorker>().build()
        val workManager = WorkManager.getInstance(context)
        workManager.enqueueUniqueWork(
            WorkManagerReminderScheduler.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneTimeRequest,
        ).result.get()
        val deadline = System.currentTimeMillis() + 5_000L
        var workerInfo = workManager.getWorkInfoById(oneTimeRequest.id).get()
        while (workerInfo != null && !workerInfo.state.isFinished && System.currentTimeMillis() < deadline) {
            Thread.sleep(50L)
            workerInfo = workManager.getWorkInfoById(oneTimeRequest.id).get()
        }
        assertEquals(WorkInfo.State.SUCCEEDED, workerInfo?.state)

        // Dependent chained work should now be ENQUEUED for tomorrow
        val chainDeadline = System.currentTimeMillis() + 3_000L
        var uniqueInfos = workManager.getWorkInfosForUniqueWork(WorkManagerReminderScheduler.UNIQUE_WORK_NAME).get()
        while (uniqueInfos.none { it.state == WorkInfo.State.ENQUEUED } && System.currentTimeMillis() < chainDeadline) {
            Thread.sleep(50L)
            uniqueInfos = workManager.getWorkInfosForUniqueWork(WorkManagerReminderScheduler.UNIQUE_WORK_NAME).get()
        }
        assertTrue(uniqueInfos.any { it.state == WorkInfo.State.ENQUEUED })
        scheduler.cancelDailyReminder()
        prefs.clearAll()

        // Verify built Notification object enforces VISIBILITY_PRIVATE + scrubbed lockscreen publicVersion
        val summary = ReminderSummaryFormatter.format(tomorrowCases, tomorrow)!!
        val notification = ReminderNotifier.buildNotification(context, summary)
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        assertNotNull(notification.contentIntent)
        val publicNotification = notification.publicVersion
        assertNotNull(publicNotification)
        val publicText = publicNotification!!.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertTrue(publicText.contains("1 hearing on 31 Dec 2026"))
        assertFalse(publicText.contains("Vikram Kapoor"))
        assertFalse(publicText.contains("Kapoor vs. State"))
        assertFalse(publicText.contains("Internal advocate note"))

        // Verify WhatsApp URI/Intent construction and direct WhatsAppHelper return values
        val uri = WhatsAppHelper.buildWhatsAppUri("919810012345", "Hello & नमस्ते")
        assertEquals("whatsapp", uri.scheme)
        assertEquals("send", uri.authority)
        assertEquals("919810012345", uri.getQueryParameter("phone"))
        assertEquals("Hello & नमस्ते", uri.getQueryParameter("text"))
        val intent = WhatsAppHelper.buildWhatsAppIntent(uri, "com.whatsapp")
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("com.whatsapp", intent.`package`)
        assertEquals(
            WhatsAppLaunchResult.InvalidPhoneNumber,
            WhatsAppHelper.openWhatsAppDraft(context, activeCase.copy(phone = "invalid")),
        )

        val hasWhatsApp = listOf("com.whatsapp", "com.whatsapp.w4b").any { pkg ->
            runCatching {
                context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                true
            }.getOrDefault(false)
        }
        if (!hasWhatsApp) {
            val result = WhatsAppHelper.openWhatsAppDraft(context, activeCase)
            assertTrue(result is WhatsAppLaunchResult.WhatsAppNotInstalled)
        }

        // Notification helper returns false cleanly without crashing when runtime permission is absent
        if (!ReminderNotifier.canPostNotifications(context)) {
            assertFalse(
                ReminderNotifier.showTomorrowHearingsNotification(
                    context = context,
                    tomorrowCases = tomorrowCases,
                    tomorrowDate = tomorrow,
                ),
            )
        }

        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = repository,
            customReminderPreferences = SharedPreferencesReminderPreferences(context).apply { clearAll() },
            customReminderScheduler = scheduler,
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = container)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Kapoor vs. State").fetchSemanticsNodes().isNotEmpty()
        }

        // Case with phone: tap "Message client" -> WhatsApp missing on test emulator -> dialog + copy fallback
        composeRule.onNodeWithText("Kapoor vs. State").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("message_client_button"))
        composeRule.onNodeWithTag("message_client_button").assertIsEnabled().performClick()

        if (!hasWhatsApp) {
            composeRule.onNodeWithText("WhatsApp not installed").assertIsDisplayed()
            val previewNode = composeRule.onNodeWithTag("whatsapp_missing_draft_preview")
                .assertIsDisplayed()
                .fetchSemanticsNode()
            val previewText = previewNode.config[SemanticsProperties.Text]
                .joinToString("") { it.text }
            assertTrue(previewText.contains("Vikram Kapoor"))
            assertFalse(previewText.contains("Internal advocate note only"))
            composeRule.onNodeWithTag("copy_whatsapp_draft_button").performClick()

            var clipboardText = ""
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                clipboardText = context.getSystemService(ClipboardManager::class.java)
                    ?.primaryClip
                    ?.getItemAt(0)
                    ?.text
                    ?.toString()
                    .orEmpty()
            }
            assertTrue(clipboardText.contains("Vikram Kapoor"))
            assertTrue(clipboardText.contains("Kapoor vs. State"))
            assertTrue(clipboardText.contains("31 Dec 2026"))
            assertFalse(clipboardText.contains("Internal advocate note only"))
        }
    }

    @Test
    fun noPhoneDisablesMessageButtonInjectedWhatsAppWorksAndPermissionRefusalAndBlockedNoticesShow() {
        dbFile.delete()
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
        openDb = db
        val repository = OfflineCaseRepository(db.caseDao(), fixedClock)

        runBlocking {
            repository.saveCase(
                LegalCase(
                    title = "No Phone Case",
                    caseNumber = "CS/11/2026",
                    court = "Tis Hazari",
                    clientName = "Neha Gupta",
                    phone = null,
                    nextDate = LocalDate.of(2026, 12, 31),
                ),
            )
            repository.saveCase(
                LegalCase(
                    title = "Phone Ready Case",
                    caseNumber = "CS/12/2026",
                    court = "Saket",
                    clientName = "Amit Jain",
                    phone = "+919810099887",
                    nextDate = LocalDate.of(2026, 12, 31),
                ),
            )
        }

        val launchedCases = mutableListOf<String>()
        var simulatedGrantNextRequest = false
        val fakePrefs = object : ReminderPreferences {
            var enabled = false
            override fun isDailyReminderEnabled() = enabled
            override fun setDailyReminderEnabled(enabled: Boolean) { this.enabled = enabled }
            override fun clearAll() { enabled = false }
        }
        val fakeScheduler = object : ReminderScheduler {
            override fun scheduleDailyReminder() = Unit
            override fun scheduleNextDailyReminder() = Unit
            override fun ensureDailyReminderScheduled() = Unit
            override fun cancelDailyReminder() = Unit
        }

        val container = AppContainer(
            context = context,
            clock = fixedClock,
            customCaseRepository = repository,
            customReminderPreferences = fakePrefs,
            customReminderScheduler = fakeScheduler,
            customNotificationsAllowed = { false },
        )

        composeRule.setContent {
            CaseDiaryTheme {
                CaseDiaryApp(
                    appContainer = container,
                    onMessageClient = { legalCase ->
                        launchedCases.add(legalCase.title)
                        WhatsAppLaunchResult.Launched
                    },
                    onRequestNotificationPermission = { onResult ->
                        onResult(simulatedGrantNextRequest)
                    },
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("No Phone Case").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify disabled Message client button + hint for missing phone
        composeRule.onNodeWithText("No Phone Case").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("message_client_button"))
        composeRule.onNodeWithTag("message_client_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("message_client_no_phone_hint"))
        composeRule.onNodeWithTag("message_client_no_phone_hint").assertIsDisplayed()

        // Navigate back to Home -> test Phone Ready Case invokes injected WhatsApp launcher
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Phone Ready Case").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Phone Ready Case").performClick()
        composeRule.onNodeWithTag("case_detail_list").performScrollToNode(hasTestTag("message_client_button"))
        composeRule.onNodeWithTag("message_client_button").assertIsEnabled().performClick()
        assertEquals(listOf("Phone Ready Case"), launchedCases)

        // Open Settings -> toggle Switch ON with permission refused -> Switch stays OFF & refusal notice displays
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Phone Ready Case").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("daily_reminder_switch").assertIsOff().performClick()

        composeRule.onNodeWithTag("daily_reminder_switch").assertIsOff()
        composeRule.onNodeWithTag("notification_permission_notice").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Notification permission was refused, so daily reminders stay off. You can allow notifications anytime in system settings.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("open_notification_settings_button").assertIsDisplayed()

        // Toggle Switch ON when permission granted yet system toggle blocked -> blocked notice displays
        simulatedGrantNextRequest = true
        composeRule.onNodeWithTag("daily_reminder_switch").performClick()
        composeRule.onNodeWithTag("daily_reminder_switch").assertIsOff()
        composeRule.onNodeWithText(
            "Notifications are turned off for CaseDiary in system settings. Enable them to receive reminders.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("open_notification_settings_button").assertIsDisplayed()
    }

    @Test
    fun minimalCaseWithEmptyClientNameAndCaseNumberGeneratesCleanWhatsAppDraftOnAndroid() {
        val minimalCase = LegalCase(
            id = 10L,
            title = "urgent stay application",
            caseNumber = "",
            court = "High Court of Delhi",
            clientName = "",
            phone = "+919810012345",
            nextDate = LocalDate.of(2026, 12, 31),
        )
        val draft = WhatsAppHelper.buildHearingDraft(context, minimalCase)
        assertTrue(draft.startsWith("Hello, reminder for your hearing in urgent stay application before High Court of Delhi"))
        assertFalse(draft.contains("()"))
        assertFalse(draft.contains("Hello ,"))
    }
}
