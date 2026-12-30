package com.casediary.app.ui.cases

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casediary.app.R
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
    @StringRes val errorMessageRes: Int? = null,
)

class CaseDetailViewModel(
    private val caseId: Long,
    private val caseRepository: CaseRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val actionState = MutableStateFlow(ActionState())
    private val _feedbackEvents = Channel<Int>(Channel.BUFFERED)
    val feedbackEvents: Flow<Int> = _feedbackEvents.receiveAsFlow()

    private data class ActionState(
        val isBusy: Boolean = false,
        val isDeleted: Boolean = false,
        @StringRes val errorMessageRes: Int? = null,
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
        val loadErrorRes = when {
            caseResult.isFailure -> R.string.error_load_case_details
            hearingsResult.isFailure -> R.string.error_load_hearing_history
            else -> null
        }
        CaseDetailUiState(
            caseItem = loadedCase,
            hearings = loadedHearings,
            isLoading = false,
            isBusy = action.isBusy,
            isDeleted = action.isDeleted,
            errorMessageRes = action.errorMessageRes ?: loadErrorRes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CaseDetailUiState(),
    )

    fun closeCase(closingNote: String) {
        if (actionState.value.isBusy || actionState.value.isDeleted) return
        actionState.value = actionState.value.copy(isBusy = true, errorMessageRes = null)
        viewModelScope.launch {
            try {
                val closed = caseRepository.closeCase(
                    caseId = caseId,
                    closingNote = closingNote.trim().ifEmpty { null },
                )
                if (closed) {
                    actionState.value = ActionState(isBusy = false)
                    _feedbackEvents.trySend(R.string.feedback_case_closed)
                } else {
                    actionState.value = ActionState(
                        isBusy = false,
                        errorMessageRes = R.string.error_case_already_closed,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                actionState.value = ActionState(
                    isBusy = false,
                    errorMessageRes = R.string.error_close_case,
                )
            }
        }
    }

    fun reopenCase() {
        if (actionState.value.isBusy || actionState.value.isDeleted) return
        actionState.value = actionState.value.copy(isBusy = true, errorMessageRes = null)
        viewModelScope.launch {
            try {
                val reopened = caseRepository.reopenCase(
                    caseId = caseId,
                    nextDate = LocalDate.now(clock).plusDays(1),
                )
                if (reopened) {
                    actionState.value = ActionState(isBusy = false)
                    _feedbackEvents.trySend(R.string.feedback_case_reopened)
                } else {
                    actionState.value = ActionState(
                        isBusy = false,
                        errorMessageRes = R.string.error_case_already_open,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                actionState.value = ActionState(
                    isBusy = false,
                    errorMessageRes = R.string.error_reopen_case,
                )
            }
        }
    }

    fun deleteCase() {
        if (actionState.value.isBusy || actionState.value.isDeleted) return
        actionState.value = actionState.value.copy(isBusy = true, errorMessageRes = null)
        viewModelScope.launch {
            try {
                val deleted = caseRepository.deleteCase(caseId)
                if (deleted) {
                    actionState.value = ActionState(isBusy = false, isDeleted = true)
                } else {
                    actionState.value = ActionState(
                        isBusy = false,
                        isDeleted = false,
                        errorMessageRes = R.string.error_case_already_removed,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                actionState.value = ActionState(
                    isBusy = false,
                    isDeleted = false,
                    errorMessageRes = R.string.error_delete_case,
                )
            }
        }
    }

    fun clearError() {
        actionState.value = actionState.value.copy(errorMessageRes = null)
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
