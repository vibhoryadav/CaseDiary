package com.casediary.app.ui.cases

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.casediary.app.R
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class RecordHearingUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val notFound: Boolean = false,
    val isClosed: Boolean = false,
    @StringRes val loadErrorRes: Int? = null,
    val caseTitle: String = "",
    val caseNumber: String = "",
    val practiceSector: PracticeSector? = null,
    val practiceArea: PracticeArea? = null,
    val hearingDate: LocalDate = LocalDate.ofEpochDay(0L),
    val summary: String = "",
    val stage: String = "",
    val nextDate: LocalDate = LocalDate.ofEpochDay(0L),
    @StringRes val summaryErrorRes: Int? = null,
    @StringRes val saveErrorRes: Int? = null,
)

class RecordHearingViewModel(
    private val caseId: Long,
    private val caseRepository: CaseRepository,
    private val savedStateHandle: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val hasInvalidId = caseId <= 0L
    private val isInitialized = savedStateHandle.get<Boolean>(KEY_INITIALIZED) == true

    private val _uiState = MutableStateFlow(
        RecordHearingUiState(
            isLoading = !hasInvalidId,
            notFound = hasInvalidId,
            summary = savedStateHandle.get<String>(KEY_SUMMARY).orEmpty(),
            stage = savedStateHandle.get<String>(KEY_STAGE).orEmpty(),
            nextDate = savedStateHandle.get<Long>(KEY_NEXT_DATE_EPOCH_DAY)
                ?.let(LocalDate::ofEpochDay)
                ?: LocalDate.now(clock).plusDays(7),
        ),
    )
    val uiState: StateFlow<RecordHearingUiState> = _uiState.asStateFlow()

    init {
        if (!hasInvalidId) {
            loadCase(caseId)
        }
    }

    fun retryLoad() {
        if (hasInvalidId || _uiState.value.isLoading || _uiState.value.loadErrorRes == null) return
        _uiState.update { it.copy(isLoading = true, loadErrorRes = null) }
        loadCase(caseId)
    }

    private fun loadCase(id: Long) {
        viewModelScope.launch {
            try {
                val existing = caseRepository.getCaseById(id)
                if (existing == null) {
                    _uiState.update { it.copy(isLoading = false, notFound = true, loadErrorRes = null) }
                } else {
                    val today = LocalDate.now(clock)
                    val defaultNext = maxOf(existing.nextDate, today).plusDays(7)
                    val resolvedNext = if (isInitialized) {
                        savedStateHandle.get<Long>(KEY_NEXT_DATE_EPOCH_DAY)
                            ?.let(LocalDate::ofEpochDay)
                            ?: defaultNext
                    } else {
                        savedStateHandle[KEY_NEXT_DATE_EPOCH_DAY] = defaultNext.toEpochDay()
                        savedStateHandle[KEY_STAGE] = existing.stage
                        savedStateHandle[KEY_INITIALIZED] = true
                        defaultNext
                    }
                    val resolvedStage = if (isInitialized) {
                        savedStateHandle.get<String>(KEY_STAGE).orEmpty()
                    } else {
                        existing.stage
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadErrorRes = null,
                            isClosed = existing.isClosed,
                            caseTitle = existing.title,
                            caseNumber = existing.caseNumber,
                            practiceSector = existing.resolvedSector,
                            practiceArea = existing.practiceArea,
                            hearingDate = existing.nextDate,
                            stage = resolvedStage,
                            nextDate = resolvedNext,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadErrorRes = R.string.error_load_case_details,
                    )
                }
            }
        }
    }

    fun onSummaryChange(value: String) {
        val filtered = InputSanitizer.filterTypingMultiline(value, InputLimits.HEARING_SUMMARY_MAX)
        savedStateHandle[KEY_SUMMARY] = filtered
        _uiState.update { it.copy(summary = filtered, summaryErrorRes = null, saveErrorRes = null) }
    }

    fun appendSummarySnippet(snippet: String) {
        val current = _uiState.value.summary.trim()
        val combined = if (current.isEmpty()) snippet else "$current; $snippet"
        onSummaryChange(combined)
    }

    fun onStageChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.STAGE_MAX)
        savedStateHandle[KEY_STAGE] = filtered
        savedStateHandle[KEY_INITIALIZED] = true
        _uiState.update { it.copy(stage = filtered, saveErrorRes = null) }
    }

    fun onNextDateChange(date: LocalDate) {
        savedStateHandle[KEY_NEXT_DATE_EPOCH_DAY] = date.toEpochDay()
        savedStateHandle[KEY_INITIALIZED] = true
        _uiState.update { it.copy(nextDate = date, saveErrorRes = null) }
    }

    fun quickSetNextDateDays(days: Long) {
        val anchor = maxOf(_uiState.value.hearingDate, LocalDate.now(clock))
        onNextDateChange(anchor.plusDays(days))
    }

    fun quickSetNextDateMonths(months: Long) {
        val anchor = maxOf(_uiState.value.hearingDate, LocalDate.now(clock))
        onNextDateChange(anchor.plusMonths(months))
    }

    fun saveHearing() {
        val current = _uiState.value
        if (current.isLoading ||
            current.isSaving ||
            current.isSaved ||
            current.notFound ||
            current.isClosed ||
            current.loadErrorRes != null
        ) {
            return
        }

        val cleanSummary = InputSanitizer.sanitizeMultiline(current.summary, InputLimits.HEARING_SUMMARY_MAX)
        if (cleanSummary.isEmpty()) {
            _uiState.update { it.copy(summaryErrorRes = R.string.error_hearing_summary_required) }
            return
        }
        val cleanStage = InputSanitizer.sanitizeSingleLine(current.stage, InputLimits.STAGE_MAX)

        _uiState.update { it.copy(isSaving = true, saveErrorRes = null) }
        viewModelScope.launch {
            try {
                val updated = caseRepository.recordHearingUpdate(
                    caseId = caseId,
                    summary = cleanSummary,
                    nextDate = current.nextDate,
                    stage = cleanStage,
                )
                if (updated) {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                } else {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            saveErrorRes = R.string.error_case_update_unavailable,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveErrorRes = R.string.error_save_hearing,
                    )
                }
            }
        }
    }

    companion object {
        const val MAX_SUMMARY_LENGTH = InputLimits.HEARING_SUMMARY_MAX
        private const val KEY_INITIALIZED = "hearing_initialized"
        private const val KEY_SUMMARY = "hearing_summary"
        private const val KEY_STAGE = "hearing_stage"
        private const val KEY_NEXT_DATE_EPOCH_DAY = "hearing_next_date_epoch_day"

        fun factory(
            caseId: Long,
            caseRepository: CaseRepository,
            clock: Clock = Clock.systemDefaultZone(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T {
                return RecordHearingViewModel(
                    caseId = caseId,
                    caseRepository = caseRepository,
                    savedStateHandle = extras.createSavedStateHandle(),
                    clock = clock,
                ) as T
            }
        }
    }
}
