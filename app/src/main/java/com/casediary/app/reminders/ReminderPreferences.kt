package com.casediary.app.reminders

import android.content.Context
import androidx.core.content.edit

interface ReminderPreferences {
    fun isDailyReminderEnabled(): Boolean
    fun setDailyReminderEnabled(enabled: Boolean)
    fun getLanguageTag(): String? = null
    fun setLanguageTag(tag: String) = Unit
    fun clearReminderState() = clearAll()
    fun clearAll()
}

class SharedPreferencesReminderPreferences(
    context: Context,
) : ReminderPreferences {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    override fun isDailyReminderEnabled(): Boolean {
        return prefs.getBoolean(KEY_DAILY_REMINDER_ENABLED, false)
    }

    override fun setDailyReminderEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DAILY_REMINDER_ENABLED, enabled) }
    }

    override fun getLanguageTag(): String? {
        return prefs.getString(KEY_APP_LANGUAGE_TAG, null)
    }

    override fun setLanguageTag(tag: String) {
        prefs.edit { putString(KEY_APP_LANGUAGE_TAG, tag) }
    }

    override fun clearReminderState() {
        prefs.edit { remove(KEY_DAILY_REMINDER_ENABLED) }
    }

    override fun clearAll() {
        prefs.edit { clear() }
    }

    companion object {
        const val PREFS_NAME = "casediary_preferences"
        private const val KEY_DAILY_REMINDER_ENABLED = "daily_reminder_enabled"
        private const val KEY_APP_LANGUAGE_TAG = "app_language_tag"
    }
}
