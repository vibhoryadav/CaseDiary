package com.casediary.app.ui.theme

import com.casediary.app.reminders.ReminderPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ThemeSelection(
    val palette: AppThemePalette = AppThemePalette.DEFAULT,
    val darkMode: AppDarkModePreference = AppDarkModePreference.DEFAULT,
)

interface AppThemeController {
    val selection: StateFlow<ThemeSelection>
    fun setPalette(palette: AppThemePalette)
    fun setDarkMode(darkMode: AppDarkModePreference)
}

class PrefsAppThemeController(
    private val preferences: ReminderPreferences,
) : AppThemeController {

    private val _selection = MutableStateFlow(
        ThemeSelection(
            palette = AppThemePalette.fromStorageKey(preferences.getThemePaletteKey()),
            darkMode = AppDarkModePreference.fromStorageKey(preferences.getDarkModeKey()),
        ),
    )
    override val selection: StateFlow<ThemeSelection> = _selection.asStateFlow()

    override fun setPalette(palette: AppThemePalette) {
        preferences.setThemePaletteKey(palette.storageKey)
        _selection.update { it.copy(palette = palette) }
    }

    override fun setDarkMode(darkMode: AppDarkModePreference) {
        preferences.setDarkModeKey(darkMode.storageKey)
        _selection.update { it.copy(darkMode = darkMode) }
    }
}
