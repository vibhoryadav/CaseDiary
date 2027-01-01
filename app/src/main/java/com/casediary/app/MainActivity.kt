package com.casediary.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.reminders.ReminderNotifier
import com.casediary.app.ui.CaseDiaryApp
import com.casediary.app.ui.theme.AppDarkModePreference
import com.casediary.app.ui.theme.CaseDiaryTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as CaseDiaryApplication).appContainer
        ReminderNotifier.updateChannelLocaleIfExists(
            LocaleContextHelper.localizedContext(this, appContainer.reminderPreferences),
        )
        setContent {
            val themeSelection by appContainer.themeController.selection.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val resolvedDark = when (themeSelection.darkMode) {
                AppDarkModePreference.SYSTEM -> systemDark
                AppDarkModePreference.LIGHT -> false
                AppDarkModePreference.DARK -> true
            }
            CaseDiaryTheme(
                darkTheme = resolvedDark,
                palette = themeSelection.palette,
            ) {
                CaseDiaryApp(appContainer = appContainer)
            }
        }
    }
}
