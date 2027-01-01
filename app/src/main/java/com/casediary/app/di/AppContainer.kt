package com.casediary.app.di

import android.content.Context
import com.casediary.app.data.db.CaseDiaryDatabase
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.AppPracticeController
import com.casediary.app.domain.model.PrefsAppPracticeController
import com.casediary.app.localization.AppCompatLanguageController
import com.casediary.app.localization.AppLanguageController
import com.casediary.app.reminders.ReminderNotifier
import com.casediary.app.reminders.ReminderPreferences
import com.casediary.app.reminders.ReminderScheduler
import com.casediary.app.reminders.SharedPreferencesReminderPreferences
import com.casediary.app.reminders.WorkManagerReminderScheduler
import com.casediary.app.ui.theme.AppThemeController
import com.casediary.app.ui.theme.PrefsAppThemeController
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

private class DynamicSystemZoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}

open class AppContainer(
    context: Context,
    val clock: Clock = DynamicSystemZoneClock(),
    private val customCaseRepository: CaseRepository? = null,
    private val customReminderPreferences: ReminderPreferences? = null,
    private val customReminderScheduler: ReminderScheduler? = null,
    private val customNotificationsAllowed: (() -> Boolean)? = null,
    private val customLanguageController: AppLanguageController? = null,
    private val customThemeController: AppThemeController? = null,
    private val customPracticeController: AppPracticeController? = null,
) {
    private val appContext = context.applicationContext

    open val database: CaseDiaryDatabase by lazy {
        CaseDiaryDatabase.getInstance(appContext)
    }

    open val caseRepository: CaseRepository by lazy {
        customCaseRepository ?: OfflineCaseRepository(
            caseDao = database.caseDao(),
            clock = clock,
        )
    }

    open val reminderPreferences: ReminderPreferences by lazy {
        customReminderPreferences ?: SharedPreferencesReminderPreferences(appContext)
    }

    open val reminderScheduler: ReminderScheduler by lazy {
        customReminderScheduler ?: WorkManagerReminderScheduler(
            context = appContext,
            clock = clock,
            reminderPreferences = reminderPreferences,
        )
    }

    open val languageController: AppLanguageController by lazy {
        customLanguageController ?: AppCompatLanguageController(
            context = appContext,
            reminderPreferences = reminderPreferences,
        )
    }

    open val themeController: AppThemeController by lazy {
        customThemeController ?: PrefsAppThemeController(
            preferences = reminderPreferences,
        )
    }

    open val practiceController: AppPracticeController by lazy {
        customPracticeController ?: PrefsAppPracticeController(
            preferences = reminderPreferences,
        )
    }

    open fun areNotificationsAllowed(): Boolean {
        return customNotificationsAllowed?.invoke() ?: ReminderNotifier.canPostNotifications(appContext)
    }
}
