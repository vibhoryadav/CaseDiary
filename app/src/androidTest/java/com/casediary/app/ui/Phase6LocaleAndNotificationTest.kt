package com.casediary.app.ui

import android.app.LocaleManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.casediary.app.CaseDiaryApplication
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.localization.AppLanguage
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.reminders.ReminderExecutionStatus
import com.casediary.app.reminders.ReminderNotificationContent
import com.casediary.app.reminders.ReminderNotifier
import com.casediary.app.reminders.ReminderPreferences
import com.casediary.app.reminders.ReminderScheduler
import com.casediary.app.reminders.ReminderSummaryFormatter
import com.casediary.app.reminders.SharedPreferencesReminderPreferences
import com.casediary.app.reminders.executeTomorrowHearingsReminder
import com.casediary.app.util.DateFormatters
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class Phase6LocaleAndNotificationTest {

    private val app: CaseDiaryApplication
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
        ReminderNotifier.cancelNotification(app)
    }

    @After
    fun tearDown() {
        resetAppLocaleToDefaultForTests(app)
        runBlocking {
            app.appContainer.caseRepository.deleteAllData()
        }
        ReminderNotifier.cancelNotification(app)
    }

    @Test
    fun sharedPreferencesClearReminderStatePreservesLanguageTagWhileClearAllWipesBoth() {
        val prefs = SharedPreferencesReminderPreferences(app)
        prefs.setDailyReminderEnabled(true)
        prefs.setLanguageTag("hi")

        prefs.clearReminderState()
        assertFalse(prefs.isDailyReminderEnabled())
        assertEquals("hi", prefs.getLanguageTag())

        prefs.clearAll()
        assertFalse(prefs.isDailyReminderEnabled())
        assertNull(prefs.getLanguageTag())
    }

    @Test
    fun coldProcessLanguageAndNotificationRespectLocaleManagerAndSystemDefaultOverride() {
        val prefs = SharedPreferencesReminderPreferences(app)
        val controller = app.appContainer.languageController

        // Without any active AppCompatActivity, setting Hindi updates LocaleManager + localizedContext
        controller.setLanguage(AppLanguage.HINDI)
        assertEquals(AppLanguage.HINDI, controller.currentLanguage())

        val hindiContext: Context = LocaleContextHelper.localizedContext(app, prefs)
        val sampleDate = LocalDate.of(2026, 12, 31)
        val expectedHindiDate = DateFormatters.formatDisplayDate(sampleDate, Locale.forLanguageTag("hi-IN"))
        val cases = listOf(
            LegalCase(
                id = 1L,
                title = "शर्मा बनाम वर्मा",
                caseNumber = "CS/1/2026",
                court = "साकेत न्यायालय",
                clientName = "राजेश शर्मा",
                nextDate = sampleDate,
                notes = "Secret notes",
            ),
        )
        val hindiContent = ReminderSummaryFormatter.format(hindiContext, cases, sampleDate)
        assertNotNull(hindiContent)
        hindiContent!!
        assertTrue(hindiContent.title.contains("कल 1 सुनवाई"))
        assertTrue(hindiContent.title.contains(expectedHindiDate))
        assertTrue(hindiContent.contentText.contains("शर्मा बनाम वर्मा"))
        assertEquals("कल की सुनवाई का रिमाइंडर", hindiContent.publicTitle)
        assertTrue(hindiContent.publicText.contains("1 सुनवाई"))
        assertTrue(hindiContent.publicText.contains(expectedHindiDate))
        assertFalse(hindiContent.publicText.contains("राजेश शर्मा"))
        assertFalse(hindiContent.publicText.contains("Secret notes"))

        val notification = ReminderNotifier.buildNotification(hindiContext, hindiContent)
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        assertNotNull(notification.publicVersion)

        // On Android 13+, clearing LocaleManager ("System default" in OS Settings) wins over stale prefs
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = app.getSystemService(LocaleManager::class.java)!!
            localeManager.applicationLocales = LocaleList.getEmptyLocaleList()

            assertEquals("hi", prefs.getLanguageTag())
            assertEquals(AppLanguage.ENGLISH, controller.currentLanguage())

            val systemDefaultContext = LocaleContextHelper.localizedContext(app, prefs)
            val systemContent = ReminderSummaryFormatter.format(systemDefaultContext, cases, sampleDate)
            assertNotNull(systemContent)
            assertEquals("1 hearing tomorrow (31 Dec 2026)", systemContent!!.title)
        }
    }

    @Test
    fun notificationChannelUpdatesLocaleOnLanguageSwitchWithoutCreatingPrematurely() {
        val manager = app.getSystemService(NotificationManager::class.java)!!
        manager.deleteNotificationChannel(ReminderNotifier.CHANNEL_ID)
        assertNull(manager.getNotificationChannel(ReminderNotifier.CHANNEL_ID))

        // Must not prematurely create channel when no channel exists yet
        ReminderNotifier.updateChannelLocaleIfExists(app)
        assertNull(manager.getNotificationChannel(ReminderNotifier.CHANNEL_ID))

        // Create channel in English while reminders remain off, then switch to Hindi
        val enContext = LocaleContextHelper.createLocalizedContext(app, "en")
        ReminderNotifier.ensureChannel(enContext)
        assertEquals(
            "Tomorrow's hearings",
            manager.getNotificationChannel(ReminderNotifier.CHANNEL_ID)?.name?.toString(),
        )

        app.appContainer.languageController.setLanguage(AppLanguage.HINDI)
        assertEquals(
            "कल की सुनवाई",
            manager.getNotificationChannel(ReminderNotifier.CHANNEL_ID)?.name?.toString(),
        )
    }

    @Test
    fun executeTomorrowHearingsReminderUsesLocalizedHindiContextEndToEnd() = runBlocking {
        val container = app.appContainer
        val tomorrow = LocalDate.now(container.clock).plusDays(1)
        val expectedHindiDate = DateFormatters.formatDisplayDate(tomorrow, Locale.forLanguageTag("hi-IN"))

        container.caseRepository.saveCase(
            LegalCase(
                title = "पटेल बनाम राज्य",
                caseNumber = "WP/42/2026",
                court = "उच्च न्यायालय",
                clientName = "मीरा पटेल",
                nextDate = tomorrow,
                notes = "Internal advocate note",
            ),
        )
        container.languageController.setLanguage(AppLanguage.HINDI)

        val prefs = object : ReminderPreferences {
            private var enabled = true
            override fun isDailyReminderEnabled(): Boolean = enabled
            override fun setDailyReminderEnabled(enabled: Boolean) {
                this.enabled = enabled
            }
            override fun getLanguageTag(): String = "hi"
            override fun clearAll() {
                enabled = false
            }
        }
        var nextScheduledCalls = 0
        val scheduler = object : ReminderScheduler {
            override fun scheduleDailyReminder() = Unit
            override fun scheduleNextDailyReminder() {
                nextScheduledCalls++
            }
            override fun ensureDailyReminderScheduled() = Unit
            override fun cancelDailyReminder() = Unit
        }

        val localizedContext = LocaleContextHelper.localizedContext(app, prefs)
        var capturedContent: ReminderNotificationContent? = null
        var builtNotification: Notification? = null

        val status = executeTomorrowHearingsReminder(
            reminderPreferences = prefs,
            reminderScheduler = scheduler,
            caseRepository = container.caseRepository,
            clock = container.clock,
            clearNotification = {},
            postNotification = { tomorrowCases, tomorrowDate ->
                val content = ReminderSummaryFormatter.format(localizedContext, tomorrowCases, tomorrowDate)
                capturedContent = content
                if (content != null) {
                    builtNotification = ReminderNotifier.buildNotification(localizedContext, content)
                    true
                } else {
                    false
                }
            },
        )

        assertEquals(ReminderExecutionStatus.NOTIFIED, status)
        assertEquals(1, nextScheduledCalls)
        assertNotNull(capturedContent)
        assertTrue(capturedContent!!.title.contains("कल 1 सुनवाई"))
        assertTrue(capturedContent!!.title.contains(expectedHindiDate))
        assertTrue(capturedContent!!.contentText.contains("पटेल बनाम राज्य"))
        assertFalse(capturedContent!!.publicText.contains("मीरा पटेल"))
        assertFalse(capturedContent!!.publicText.contains("Internal advocate note"))
        assertNotNull(builtNotification?.publicVersion)
    }

    @Test
    fun multiLocaleResolutionMatchesHindiFallbackResources() {
        val mixedLocales = LocaleList.forLanguageTags("mr-IN,hi-IN")
        assertEquals(AppLanguage.HINDI, AppLanguage.fromPlatformLocaleList(mixedLocales))
        assertEquals(Locale.forLanguageTag("hi-IN"), LocaleContextHelper.resolveDisplayLocale(mixedLocales))
    }
}
