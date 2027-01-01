package com.casediary.app.reminders

import android.content.Context
import androidx.core.content.edit

interface ReminderPreferences {
    fun isDailyReminderEnabled(): Boolean
    fun setDailyReminderEnabled(enabled: Boolean)
    fun getLanguageTag(): String? = null
    fun setLanguageTag(tag: String) = Unit
    fun getThemePaletteKey(): String? = null
    fun setThemePaletteKey(key: String) = Unit
    fun getDarkModeKey(): String? = null
    fun setDarkModeKey(key: String) = Unit
    fun getPracticeSectorKey(): String? = null
    fun setPracticeSectorKey(key: String?) = Unit
    fun getPracticeAreaKey(): String? = null
    fun setPracticeAreaKey(key: String?) = Unit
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

    override fun getThemePaletteKey(): String? {
        return prefs.getString(KEY_THEME_PALETTE, null)
    }

    override fun setThemePaletteKey(key: String) {
        prefs.edit { putString(KEY_THEME_PALETTE, key) }
    }

    override fun getDarkModeKey(): String? {
        return prefs.getString(KEY_DARK_MODE, null)
    }

    override fun setDarkModeKey(key: String) {
        prefs.edit { putString(KEY_DARK_MODE, key) }
    }

    override fun getPracticeSectorKey(): String? {
        return prefs.getString(KEY_PRACTICE_SECTOR, null)
    }

    override fun setPracticeSectorKey(key: String?) {
        prefs.edit {
            if (key.isNullOrBlank()) {
                remove(KEY_PRACTICE_SECTOR)
            } else {
                putString(KEY_PRACTICE_SECTOR, key)
            }
        }
    }

    override fun getPracticeAreaKey(): String? {
        return prefs.getString(KEY_PRACTICE_AREA, null)
    }

    override fun setPracticeAreaKey(key: String?) {
        prefs.edit {
            if (key.isNullOrBlank()) {
                remove(KEY_PRACTICE_AREA)
            } else {
                putString(KEY_PRACTICE_AREA, key)
            }
        }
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
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_DARK_MODE = "theme_dark_mode"
        private const val KEY_PRACTICE_SECTOR = "practice_sector"
        private const val KEY_PRACTICE_AREA = "practice_area"
    }
}
