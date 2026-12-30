package com.casediary.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casediary.app.data.repository.CaseRepository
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
    val isDeletingAll: Boolean = false,
    val errorMessage: String? = null,
)

class SettingsViewModel(
    private val caseRepository: CaseRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _feedbackEvents = Channel<String>(Channel.BUFFERED)
    val feedbackEvents: Flow<String> = _feedbackEvents.receiveAsFlow()

    fun deleteAllData() {
        if (_uiState.value.isDeletingAll) return
        _uiState.update { it.copy(isDeletingAll = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                caseRepository.deleteAllData()
                _uiState.update { it.copy(isDeletingAll = false) }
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
        fun factory(caseRepository: CaseRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(caseRepository) as T
                }
            }
    }
}
