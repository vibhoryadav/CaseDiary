package com.casediary.app.ui.home

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.casediary.app.R
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.domain.model.CaseGrouping
import com.casediary.app.domain.model.GroupedCases
import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate

data class HomeUiState(
    val currentDate: LocalDate = LocalDate.ofEpochDay(0L),
    val groupedCases: GroupedCases = GroupedCases(),
    val totalCaseCount: Int = 0,
    val isLoading: Boolean = true,
    @StringRes val errorMessageRes: Int? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    caseRepository: CaseRepository,
    private val savedStateHandle: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val _searchQuery = MutableStateFlow(
        InputSanitizer.filterTypingSingleLine(
            raw = savedStateHandle.get<String>(KEY_SEARCH_QUERY).orEmpty(),
            maxLength = MAX_SEARCH_QUERY_LENGTH,
        ),
    )
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val currentDateState = MutableStateFlow(LocalDate.now(clock))
    private val retryTrigger = MutableStateFlow(0)

    private val casesStream = retryTrigger.flatMapLatest {
        caseRepository.observeCasesSortedByDate()
            .map { Result.success(it) }
            .catch { emit(Result.failure(it)) }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        casesStream,
        _searchQuery,
        currentDateState,
    ) { casesResult, query, today ->
        if (casesResult.isFailure) {
            HomeUiState(
                currentDate = today,
                groupedCases = GroupedCases(),
                totalCaseCount = 0,
                isLoading = false,
                errorMessageRes = R.string.error_load_cases,
            )
        } else {
            val allCases = casesResult.getOrDefault(emptyList())
            val effectiveQuery = if (allCases.isEmpty() && query.isNotEmpty()) {
                _searchQuery.value = ""
                savedStateHandle[KEY_SEARCH_QUERY] = ""
                ""
            } else {
                query
            }
            HomeUiState(
                currentDate = today,
                groupedCases = CaseGrouping.filterAndGroup(
                    cases = allCases,
                    today = today,
                    query = effectiveQuery,
                ),
                totalCaseCount = allCases.size,
                isLoading = false,
                errorMessageRes = null,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(
            currentDate = LocalDate.now(clock),
        ),
    )

    fun onSearchQueryChange(query: String) {
        val capped = InputSanitizer.filterTypingSingleLine(query, InputLimits.SEARCH_QUERY_MAX)
        _searchQuery.value = capped
        savedStateHandle[KEY_SEARCH_QUERY] = capped
    }

    fun clearSearchQuery() {
        _searchQuery.value = ""
        savedStateHandle[KEY_SEARCH_QUERY] = ""
    }

    fun refreshCurrentDate() {
        val today = LocalDate.now(clock)
        if (currentDateState.value != today) {
            currentDateState.value = today
        }
    }

    fun retry() {
        retryTrigger.value += 1
    }

    companion object {
        const val MAX_SEARCH_QUERY_LENGTH = InputLimits.SEARCH_QUERY_MAX
        private const val KEY_SEARCH_QUERY = "home_search_query"

        fun factory(
            caseRepository: CaseRepository,
            clock: Clock = Clock.systemDefaultZone(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T {
                return HomeViewModel(
                    caseRepository = caseRepository,
                    savedStateHandle = extras.createSavedStateHandle(),
                    clock = clock,
                ) as T
            }
        }
    }
}
