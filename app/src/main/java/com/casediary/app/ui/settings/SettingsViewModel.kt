package com.casediary.app.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casediary.app.R
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.localization.AppLanguage
import com.casediary.app.localization.AppLanguageController
import com.casediary.app.reminders.ReminderPreferences
import com.casediary.app.reminders.ReminderScheduler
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
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            currentLanguage = languageController.currentLanguage(),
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
        _uiState.update { current ->
            current.copy(
                currentLanguage = language,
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
                    ) as T
                }
            }
    }
}
