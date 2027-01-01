package com.casediary.app.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casediary.app.R
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.domain.model.AppPracticeController
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeProfileSelection
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.domain.model.PrefsAppPracticeController
import com.casediary.app.localization.AppLanguage
import com.casediary.app.localization.AppLanguageController
import com.casediary.app.reminders.ReminderPreferences
import com.casediary.app.reminders.ReminderScheduler
import com.casediary.app.ui.theme.AppDarkModePreference
import com.casediary.app.ui.theme.AppThemeController
import com.casediary.app.ui.theme.AppThemePalette
import com.casediary.app.ui.theme.PrefsAppThemeController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    val selectedPalette: AppThemePalette = AppThemePalette.DEFAULT,
    val darkModePreference: AppDarkModePreference = AppDarkModePreference.DEFAULT,
    val practiceProfile: PracticeProfileSelection = PracticeProfileSelection(),
    val isDailyReminderEnabled: Boolean = false,
    val permissionDeniedFeedback: Boolean = false,
    val notificationsBlockedInSystemSettings: Boolean = false,
    val isDeletingAll: Boolean = false,
    @StringRes val errorMessageRes: Int? = null,
)

class SettingsViewModel(
    private val caseRepository: CaseRepository,
    private val reminderPreferences: ReminderPreferences,
    private val reminderScheduler: ReminderScheduler,
    private val languageController: AppLanguageController,
    private val areNotificationsAllowed: () -> Boolean,
    private val themeController: AppThemeController = PrefsAppThemeController(reminderPreferences),
    private val practiceController: AppPracticeController = PrefsAppPracticeController(reminderPreferences),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            currentLanguage = languageController.currentLanguage(),
            selectedPalette = themeController.selection.value.palette,
            darkModePreference = themeController.selection.value.darkMode,
            practiceProfile = practiceController.selection.value,
            isDailyReminderEnabled = reminderPreferences.isDailyReminderEnabled(),
            notificationsBlockedInSystemSettings =
                reminderPreferences.isDailyReminderEnabled() && !areNotificationsAllowed(),
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _feedbackEvents = Channel<Int>(Channel.BUFFERED)
    val feedbackEvents: Flow<Int> = _feedbackEvents.receiveAsFlow()

    fun refreshReminderState() {
        val language = languageController.currentLanguage()
        val enabled = reminderPreferences.isDailyReminderEnabled()
        val allowed = areNotificationsAllowed()
        val themeSelection = themeController.selection.value
        practiceController.refresh()
        val practiceSelection = practiceController.selection.value
        _uiState.update { current ->
            current.copy(
                currentLanguage = language,
                selectedPalette = themeSelection.palette,
                darkModePreference = themeSelection.darkMode,
                practiceProfile = practiceSelection,
                isDailyReminderEnabled = enabled,
                notificationsBlockedInSystemSettings = enabled && !allowed,
                permissionDeniedFeedback = if (allowed) false else current.permissionDeniedFeedback,
            )
        }
        if (enabled && allowed) {
            reminderScheduler.ensureDailyReminderScheduled()
        }
    }

    fun onLanguageSelected(language: AppLanguage) {
        if (_uiState.value.currentLanguage == language) return
        _uiState.update { it.copy(currentLanguage = language) }
        languageController.setLanguage(language)
    }

    fun onThemePaletteSelected(palette: AppThemePalette) {
        if (_uiState.value.selectedPalette == palette) return
        themeController.setPalette(palette)
        _uiState.update { it.copy(selectedPalette = palette) }
    }

    fun onDarkModeSelected(mode: AppDarkModePreference) {
        if (_uiState.value.darkModePreference == mode) return
        themeController.setDarkMode(mode)
        _uiState.update { it.copy(darkModePreference = mode) }
    }

    fun onPracticeProfileSelected(sector: PracticeSector?, area: PracticeArea?) {
        val resolvedSector = area?.sector ?: sector
        if (_uiState.value.practiceProfile.sector == resolvedSector &&
            _uiState.value.practiceProfile.area == area
        ) {
            return
        }
        practiceController.setPracticeProfile(resolvedSector, area)
        _uiState.update {
            it.copy(practiceProfile = PracticeProfileSelection(sector = resolvedSector, area = area))
        }
    }

    fun onReminderToggleChanged(
        checked: Boolean,
        onNeedRuntimePermission: () -> Unit,
    ) {
        if (!checked) {
            reminderPreferences.setDailyReminderEnabled(false)
            reminderScheduler.cancelDailyReminder()
            _uiState.update {
                it.copy(
                    isDailyReminderEnabled = false,
                    permissionDeniedFeedback = false,
                    notificationsBlockedInSystemSettings = false,
                )
            }
            _feedbackEvents.trySend(R.string.feedback_reminder_off)
            return
        }

        if (areNotificationsAllowed()) {
            enableDailyReminder()
        } else {
            onNeedRuntimePermission()
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        if (granted && areNotificationsAllowed()) {
            enableDailyReminder()
        } else if (granted) {
            onNotificationsBlockedInSystemSettings()
        } else {
            reminderPreferences.setDailyReminderEnabled(false)
            reminderScheduler.cancelDailyReminder()
            _uiState.update {
                it.copy(
                    isDailyReminderEnabled = false,
                    permissionDeniedFeedback = true,
                    notificationsBlockedInSystemSettings = false,
                )
            }
        }
    }

    fun onNotificationsBlockedInSystemSettings() {
        reminderPreferences.setDailyReminderEnabled(false)
        reminderScheduler.cancelDailyReminder()
        _uiState.update {
            it.copy(
                isDailyReminderEnabled = false,
                permissionDeniedFeedback = false,
                notificationsBlockedInSystemSettings = true,
            )
        }
    }

    private fun enableDailyReminder() {
        reminderPreferences.setDailyReminderEnabled(true)
        reminderScheduler.scheduleDailyReminder()
        _uiState.update {
            it.copy(
                isDailyReminderEnabled = true,
                permissionDeniedFeedback = false,
                notificationsBlockedInSystemSettings = false,
            )
        }
        _feedbackEvents.trySend(R.string.feedback_reminder_on)
    }

    fun deleteAllData() {
        if (_uiState.value.isDeletingAll) return
        _uiState.update { it.copy(isDeletingAll = true, errorMessageRes = null) }
        viewModelScope.launch {
            try {
                caseRepository.deleteAllData()
                reminderScheduler.cancelDailyReminder()
                reminderPreferences.clearReminderState()
                _uiState.update {
                    it.copy(
                        isDeletingAll = false,
                        isDailyReminderEnabled = false,
                        permissionDeniedFeedback = false,
                        notificationsBlockedInSystemSettings = false,
                    )
                }
                _feedbackEvents.trySend(R.string.feedback_all_data_deleted)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isDeletingAll = false,
                        errorMessageRes = R.string.error_delete_all_data,
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessageRes = null) }
    }

    companion object {
        fun factory(
            caseRepository: CaseRepository,
            reminderPreferences: ReminderPreferences,
            reminderScheduler: ReminderScheduler,
            languageController: AppLanguageController,
            areNotificationsAllowed: () -> Boolean,
            themeController: AppThemeController = PrefsAppThemeController(reminderPreferences),
            practiceController: AppPracticeController = PrefsAppPracticeController(reminderPreferences),
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(
                        caseRepository = caseRepository,
                        reminderPreferences = reminderPreferences,
                        reminderScheduler = reminderScheduler,
                        languageController = languageController,
                        areNotificationsAllowed = areNotificationsAllowed,
                        themeController = themeController,
                        practiceController = practiceController,
                    ) as T
                }
            }
    }
}
