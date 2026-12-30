package com.casediary.app.ui.cases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CaseDetailUiState(
    val caseItem: LegalCase? = null,
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val errorMessage: String? = null,
)

class CaseDetailViewModel(
    private val caseId: Long,
    private val caseRepository: CaseRepository,
) : ViewModel() {

    private val actionState = MutableStateFlow(ActionState())

    private data class ActionState(
        val isDeleting: Boolean = false,
        val isDeleted: Boolean = false,
        val errorMessage: String? = null,
    )

    val uiState: StateFlow<CaseDetailUiState> = combine(
        caseRepository.observeCaseById(caseId)
            .map { caseItem -> Result.success(caseItem) }
            .catch { throwable -> emit(Result.failure(throwable)) },
        actionState,
    ) { loadResult, action ->
        val loadedCase = loadResult.getOrNull()
        val loadError = if (loadResult.isFailure) "Unable to load case details." else null
        CaseDetailUiState(
            caseItem = loadedCase,
            isLoading = false,
            isDeleting = action.isDeleting,
            isDeleted = action.isDeleted,
            errorMessage = action.errorMessage ?: loadError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CaseDetailUiState(),
    )

    fun deleteCase() {
        if (actionState.value.isDeleting || actionState.value.isDeleted) return
        viewModelScope.launch {
            actionState.value = actionState.value.copy(isDeleting = true, errorMessage = null)
            try {
                val deleted = caseRepository.deleteCase(caseId)
                if (deleted) {
                    actionState.value = ActionState(isDeleting = false, isDeleted = true)
                } else {
                    actionState.value = ActionState(
                        isDeleting = false,
                        isDeleted = false,
                        errorMessage = "Case was already removed.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                actionState.value = ActionState(
                    isDeleting = false,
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
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CaseDetailViewModel(
                    caseId = caseId,
                    caseRepository = caseRepository,
                ) as T
            }
        }
    }
}
