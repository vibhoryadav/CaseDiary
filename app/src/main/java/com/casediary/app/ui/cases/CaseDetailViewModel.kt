package com.casediary.app.ui.cases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.domain.model.HearingRecord
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class CaseDetailUiState(
    val caseItem: LegalCase? = null,
    val hearings: List<HearingRecord> = emptyList(),
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val isDeleted: Boolean = false,
    val errorMessage: String? = null,
)

class CaseDetailViewModel(
    private val caseId: Long,
    private val caseRepository: CaseRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val actionState = MutableStateFlow(ActionState())
    private val _feedbackEvents = Channel<String>(Channel.BUFFERED)
    val feedbackEvents: Flow<String> = _feedbackEvents.receiveAsFlow()

    private data class ActionState(
        val isBusy: Boolean = false,
        val isDeleted: Boolean = false,
        val errorMessage: String? = null,
    )

    val uiState: StateFlow<CaseDetailUiState> = combine(
        caseRepository.observeCaseById(caseId)
            .map { caseItem -> Result.success(caseItem) }
            .catch { throwable -> emit(Result.failure(throwable)) },
        caseRepository.observeHearingsForCase(caseId)
            .map { hearings -> Result.success(hearings) }
            .catch { throwable -> emit(Result.failure(throwable)) },
        actionState,
    ) { caseResult, hearingsResult, action ->
        val loadedCase = caseResult.getOrNull()
        val loadedHearings = hearingsResult.getOrDefault(emptyList())
        val loadError = when {
            caseResult.isFailure -> "Unable to load case details."
            hearingsResult.isFailure -> "Unable to load hearing history."
            else -> null
        }
        CaseDetailUiState(
            caseItem = loadedCase,
            hearings = loadedHearings,
            isLoading = false,
            isBusy = action.isBusy,
            isDeleted = action.isDeleted,
            errorMessage = action.errorMessage ?: loadError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CaseDetailUiState(),
    )

    fun closeCase(closingNote: String) {
        if (actionState.value.isBusy || actionState.value.isDeleted) return
        actionState.value = actionState.value.copy(isBusy = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val closed = caseRepository.closeCase(
                    caseId = caseId,
                    closingNote = closingNote.trim().ifEmpty { null },
                )
                if (closed) {
                    actionState.value = ActionState(isBusy = false)
                    _feedbackEvents.trySend("Case marked closed.")
                } else {
                    actionState.value = ActionState(
                        isBusy = false,
                        errorMessage = "Case is already closed or unavailable.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                actionState.value = ActionState(
                    isBusy = false,
                    errorMessage = "Could not close the case. Please try again.",
                )
            }
        }
    }

    fun reopenCase() {
        if (actionState.value.isBusy || actionState.value.isDeleted) return
        actionState.value = actionState.value.copy(isBusy = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val reopened = caseRepository.reopenCase(
                    caseId = caseId,
                    nextDate = LocalDate.now(clock).plusDays(1),
                )
                if (reopened) {
                    actionState.value = ActionState(isBusy = false)
                    _feedbackEvents.trySend("Case reopened for tomorrow.")
                } else {
                    actionState.value = ActionState(
                        isBusy = false,
                        errorMessage = "Case is already open or unavailable.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                actionState.value = ActionState(
                    isBusy = false,
                    errorMessage = "Could not reopen the case. Please try again.",
                )
            }
        }
    }

    fun deleteCase() {
        if (actionState.value.isBusy || actionState.value.isDeleted) return
        actionState.value = actionState.value.copy(isBusy = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val deleted = caseRepository.deleteCase(caseId)
                if (deleted) {
                    actionState.value = ActionState(isBusy = false, isDeleted = true)
                } else {
                    actionState.value = ActionState(
                        isBusy = false,
                        isDeleted = false,
                        errorMessage = "Case was already removed.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                actionState.value = ActionState(
                    isBusy = false,
                    isDeleted = false,
                    errorMessage = "Could not delete the case. Please try again.",
                )
            }
        }
    }

    fun clearError() {
        actionState.value = actionState.value.copy(errorMessage = null)
    }

    companion object {
        fun factory(
            caseId: Long,
            caseRepository: CaseRepository,
            clock: Clock = Clock.systemDefaultZone(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CaseDetailViewModel(
                    caseId = caseId,
                    caseRepository = caseRepository,
                    clock = clock,
                ) as T
            }
        }
    }
}
