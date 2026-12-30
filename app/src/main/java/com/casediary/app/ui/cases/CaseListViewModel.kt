package com.casediary.app.ui.cases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class CaseListUiState(
    val cases: List<LegalCase> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class CaseListViewModel(
    caseRepository: CaseRepository,
) : ViewModel() {

    val uiState: StateFlow<CaseListUiState> = caseRepository
        .observeCasesSortedByDate()
        .map { cases ->
            CaseListUiState(
                cases = cases,
                isLoading = false,
                errorMessage = null,
            )
        }
        .catch {
            emit(
                CaseListUiState(
                    cases = emptyList(),
                    isLoading = false,
                    errorMessage = "Unable to load saved cases.",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = CaseListUiState(),
        )

    companion object {
        fun factory(caseRepository: CaseRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CaseListViewModel(caseRepository) as T
                }
            }
    }
}
