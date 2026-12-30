package com.casediary.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.reminders.ReminderNotifier
import com.casediary.app.ui.CaseDiaryApp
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
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = appContainer)
            }
        }
    }
}
