package com.casediary.app

import android.app.Application
import com.casediary.app.di.AppContainer
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.reminders.ReminderNotifier

class CaseDiaryApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        LocaleContextHelper.applySavedLocaleIfUnset(appContainer.reminderPreferences)
        ReminderNotifier.updateChannelLocaleIfExists(
            LocaleContextHelper.localizedContext(this, appContainer.reminderPreferences),
        )
    }
}
