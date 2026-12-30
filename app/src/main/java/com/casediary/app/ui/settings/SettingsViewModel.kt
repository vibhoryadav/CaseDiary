package com.casediary.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casediary.app.data.repository.CaseRepository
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
    val isDailyReminderEnabled: Boolean = false,
    val permissionDeniedFeedback: Boolean = false,
    val notificationsBlockedInSystemSettings: Boolean = false,
    val isDeletingAll: Boolean = false,
    val errorMessage: String? = null,
)

class SettingsViewModel(
    private val caseRepository: CaseRepository,
    private val reminderPreferences: ReminderPreferences,
    private val reminderScheduler: ReminderScheduler,
    private val areNotificationsAllowed: () -> Boolean,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            isDailyReminderEnabled = reminderPreferences.isDailyReminderEnabled(),
            notificationsBlockedInSystemSettings =
                reminderPreferences.isDailyReminderEnabled() && !areNotificationsAllowed(),
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _feedbackEvents = Channel<String>(Channel.BUFFERED)
    val feedbackEvents: Flow<String> = _feedbackEvents.receiveAsFlow()

    fun refreshReminderState() {
        val enabled = reminderPreferences.isDailyReminderEnabled()
        val allowed = areNotificationsAllowed()
        _uiState.update { current ->
            current.copy(
                isDailyReminderEnabled = enabled,
                notificationsBlockedInSystemSettings = enabled && !allowed,
                permissionDeniedFeedback = if (allowed) false else current.permissionDeniedFeedback,
            )
        }
        if (enabled && allowed) {
            reminderScheduler.ensureDailyReminderScheduled()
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
            _feedbackEvents.trySend("Daily reminder turned off.")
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
        _feedbackEvents.trySend("Daily reminder turned on for 7:00 PM.")
    }

    fun deleteAllData() {
        if (_uiState.value.isDeletingAll) return
        _uiState.update { it.copy(isDeletingAll = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                caseRepository.deleteAllData()
                reminderScheduler.cancelDailyReminder()
                reminderPreferences.clearAll()
                _uiState.update {
                    it.copy(
                        isDeletingAll = false,
                        isDailyReminderEnabled = false,
                        permissionDeniedFeedback = false,
                        notificationsBlockedInSystemSettings = false,
                    )
                }
                _feedbackEvents.trySend("All data deleted.")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isDeletingAll = false,
                        errorMessage = "Could not delete all data. Please try again.",
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    companion object {
        fun factory(
            caseRepository: CaseRepository,
            reminderPreferences: ReminderPreferences,
            reminderScheduler: ReminderScheduler,
            areNotificationsAllowed: () -> Boolean,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(
                        caseRepository = caseRepository,
                        reminderPreferences = reminderPreferences,
                        reminderScheduler = reminderScheduler,
                        areNotificationsAllowed = areNotificationsAllowed,
                    ) as T
                }
            }
    }
}
