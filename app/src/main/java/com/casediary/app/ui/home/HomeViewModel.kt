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
import com.casediary.app.domain.model.HomeDiarySummary
import com.casediary.app.domain.model.HomeFilterMode
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.domain.model.TaskProgress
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
    val unfilteredGroupedCases: GroupedCases = GroupedCases(),
    val diarySummary: HomeDiarySummary = HomeDiarySummary(),
    val taskProgressByCase: Map<Long, TaskProgress> = emptyMap(),
    val filterMode: HomeFilterMode = HomeFilterMode.ALL,
    val selectedCourt: String? = null,
    val selectedDate: LocalDate? = null,
    val selectedSector: PracticeSector? = null,
    val totalCaseCount: Int = 0,
    val isLoading: Boolean = true,
    @StringRes val errorMessageRes: Int? = null,
) {
    val hasActiveFilter: Boolean
        get() = filterMode != HomeFilterMode.ALL ||
            selectedCourt != null ||
            selectedDate != null ||
            selectedSector != null
}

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

    private val _filterMode = MutableStateFlow(
        savedStateHandle.get<String>(KEY_FILTER_MODE)
            ?.let { raw -> HomeFilterMode.entries.firstOrNull { it.name == raw } }
            ?: HomeFilterMode.ALL,
    )
    private val _selectedCourt = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SELECTED_COURT)?.takeIf { it.isNotBlank() },
    )
    private val _selectedDate = MutableStateFlow(
        savedStateHandle.get<Long>(KEY_SELECTED_DATE_EPOCH_DAY)?.let(LocalDate::ofEpochDay),
    )
    private val _selectedSector = MutableStateFlow(
        PracticeSector.fromStorageKey(savedStateHandle.get<String>(KEY_SELECTED_SECTOR)),
    )

    private val currentDateState = MutableStateFlow(LocalDate.now(clock))
    private val retryTrigger = MutableStateFlow(0)

    private val casesStream = retryTrigger.flatMapLatest {
        caseRepository.observeCasesSortedByDate()
            .map { Result.success(it) }
            .catch { emit(Result.failure(it)) }
    }

    private val tasksStream = retryTrigger.flatMapLatest {
        caseRepository.observeTaskProgressByCase()
            .catch { emit(emptyMap()) }
    }

    private data class CoreFilterSelection(
        val query: String,
        val filterMode: HomeFilterMode,
        val selectedCourt: String?,
        val selectedDate: LocalDate?,
        val today: LocalDate,
    )

    private data class FilterSelection(
        val query: String,
        val filterMode: HomeFilterMode,
        val selectedCourt: String?,
        val selectedDate: LocalDate?,
        val today: LocalDate,
        val selectedSector: PracticeSector?,
    )

    private val coreFilterFlow = combine(
        _searchQuery,
        _filterMode,
        _selectedCourt,
        _selectedDate,
        currentDateState,
    ) { query, mode, court, date, today ->
        CoreFilterSelection(
            query = query,
            filterMode = mode,
            selectedCourt = court,
            selectedDate = date,
            today = today,
        )
    }

    private val filterFlow = combine(
        coreFilterFlow,
        _selectedSector,
    ) { core, sector ->
        FilterSelection(
            query = core.query,
            filterMode = core.filterMode,
            selectedCourt = core.selectedCourt,
            selectedDate = core.selectedDate,
            today = core.today,
            selectedSector = sector,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        casesStream,
        tasksStream,
        filterFlow,
    ) { casesResult, taskProgressMap, filters ->
        val today = filters.today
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
            val effectiveQuery = if (allCases.isEmpty() && filters.query.isNotEmpty()) {
                _searchQuery.value = ""
                savedStateHandle[KEY_SEARCH_QUERY] = ""
                ""
            } else {
                filters.query
            }
            if (allCases.isEmpty()) {
                if (_filterMode.value != HomeFilterMode.ALL) setFilterModeState(HomeFilterMode.ALL)
                if (_selectedCourt.value != null) setSelectedCourtState(null)
                if (_selectedDate.value != null) setSelectedDateState(null)
                if (_selectedSector.value != null) setSelectedSectorState(null)
            }
            val summary = CaseGrouping.summarizeDiary(cases = allCases, today = today)
            val unfilteredGroups = CaseGrouping.filterAndGroup(cases = allCases, today = today, query = "")
            val validCourt = filters.selectedCourt?.takeIf { c ->
                summary.courts.any { it.equals(c, ignoreCase = true) }
            }
            if (validCourt == null && filters.selectedCourt != null) {
                setSelectedCourtState(null)
            }
            val validSector = filters.selectedSector?.takeIf { it in summary.activeSectors }
            if (validSector == null && filters.selectedSector != null) {
                setSelectedSectorState(null)
            }
            val effectiveFilterMode = if (allCases.isEmpty()) HomeFilterMode.ALL else filters.filterMode
            val effectiveDate = if (allCases.isEmpty()) null else filters.selectedDate
            HomeUiState(
                currentDate = today,
                groupedCases = CaseGrouping.filterAndGroup(
                    cases = allCases,
                    today = today,
                    query = effectiveQuery,
                    filterMode = effectiveFilterMode,
                    selectedCourt = validCourt,
                    selectedDate = effectiveDate,
                    selectedSector = validSector,
                ),
                unfilteredGroupedCases = unfilteredGroups,
                diarySummary = summary,
                taskProgressByCase = taskProgressMap,
                filterMode = effectiveFilterMode,
                selectedCourt = validCourt,
                selectedDate = effectiveDate,
                selectedSector = validSector,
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

    private fun setFilterModeState(mode: HomeFilterMode) {
        _filterMode.value = mode
        savedStateHandle[KEY_FILTER_MODE] = mode.name
    }

    private fun setSelectedCourtState(court: String?) {
        _selectedCourt.value = court
        savedStateHandle[KEY_SELECTED_COURT] = court
    }

    private fun setSelectedSectorState(sector: PracticeSector?) {
        _selectedSector.value = sector
        savedStateHandle[KEY_SELECTED_SECTOR] = sector?.storageKey
    }

    private fun setSelectedDateState(date: LocalDate?) {
        _selectedDate.value = date
        savedStateHandle[KEY_SELECTED_DATE_EPOCH_DAY] = date?.toEpochDay()
    }

    fun onSearchQueryChange(query: String) {
        val capped = InputSanitizer.filterTypingSingleLine(query, InputLimits.SEARCH_QUERY_MAX)
        _searchQuery.value = capped
        savedStateHandle[KEY_SEARCH_QUERY] = capped
    }

    fun clearSearchQuery() {
        _searchQuery.value = ""
        savedStateHandle[KEY_SEARCH_QUERY] = ""
    }

    fun onFilterModeSelected(mode: HomeFilterMode) {
        if (mode == HomeFilterMode.ALL) {
            setFilterModeState(HomeFilterMode.ALL)
            setSelectedDateState(null)
            return
        }
        val nextMode = if (_filterMode.value == mode) HomeFilterMode.ALL else mode
        setFilterModeState(nextMode)
        if (nextMode != HomeFilterMode.ALL) {
            setSelectedDateState(null)
        }
    }

    fun onCourtFilterSelected(court: String?) {
        setSelectedCourtState(if (court != null && _selectedCourt.value == court) null else court)
    }

    fun onSectorFilterSelected(sector: PracticeSector?) {
        setSelectedSectorState(if (sector != null && _selectedSector.value == sector) null else sector)
    }

    fun onDateFilterSelected(date: LocalDate?) {
        val nextDate = if (date != null && _selectedDate.value == date) null else date
        setSelectedDateState(nextDate)
        if (nextDate != null) {
            setFilterModeState(HomeFilterMode.ALL)
        }
    }

    fun clearAllFilters() {
        _searchQuery.value = ""
        savedStateHandle[KEY_SEARCH_QUERY] = ""
        setFilterModeState(HomeFilterMode.ALL)
        setSelectedCourtState(null)
        setSelectedDateState(null)
        setSelectedSectorState(null)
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
        private const val KEY_FILTER_MODE = "home_filter_mode"
        private const val KEY_SELECTED_COURT = "home_selected_court"
        private const val KEY_SELECTED_SECTOR = "home_selected_sector"
        private const val KEY_SELECTED_DATE_EPOCH_DAY = "home_selected_date_epoch_day"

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
