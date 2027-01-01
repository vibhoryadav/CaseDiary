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
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeCatalog
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import com.casediary.app.util.PhoneFormatter
import com.casediary.app.util.PhoneParseResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class CaseFormUiState(
    val isEditMode: Boolean = false,
    val isClosed: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val savedCaseId: Long? = null,
    val notFound: Boolean = false,
    @StringRes val loadErrorRes: Int? = null,
    val title: String = "",
    val caseNumber: String = "",
    val cnr: String = "",
    val court: String = "",
    val courtRoom: String = "",
    val clientName: String = "",
    val opposingCounsel: String = "",
    val phone: String = "",
    val stage: String = "",
    val practiceSector: PracticeSector? = null,
    val practiceArea: PracticeArea? = null,
    val isUrgent: Boolean = false,
    val nextDate: LocalDate = LocalDate.ofEpochDay(0L),
    val notes: String = "",
    @StringRes val titleErrorRes: Int? = null,
    @StringRes val courtErrorRes: Int? = null,
    @StringRes val phoneErrorRes: Int? = null,
    @StringRes val saveErrorRes: Int? = null,
) {
    val hasOptionalDetails: Boolean
        get() = caseNumber.isNotBlank() ||
            cnr.isNotBlank() ||
            courtRoom.isNotBlank() ||
            clientName.isNotBlank() ||
            opposingCounsel.isNotBlank() ||
            phone.isNotBlank() ||
            stage.isNotBlank() ||
            practiceSector != null ||
            practiceArea != null ||
            isUrgent ||
            notes.isNotBlank()
}

class CaseFormViewModel(
    private val isEditMode: Boolean,
    private val caseId: Long?,
    private val caseRepository: CaseRepository,
    private val savedStateHandle: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
    initialPracticeSector: PracticeSector? = null,
    initialPracticeArea: PracticeArea? = null,
) : ViewModel() {

    private val defaultNextDate = LocalDate.now(clock).plusDays(1)
    private val isInitializedInSavedState = savedStateHandle.get<Boolean>(KEY_INITIALIZED) == true
    private val hasInvalidEditId = isEditMode && (caseId == null || caseId <= 0L)

    private val resolvedDefaultArea = initialPracticeArea
    private val resolvedDefaultSector = resolvedDefaultArea?.sector ?: initialPracticeSector

    private val _uiState = MutableStateFlow(
        CaseFormUiState(
            isEditMode = isEditMode,
            isClosed = savedStateHandle.get<Boolean>(KEY_IS_CLOSED) == true,
            isLoading = isEditMode && !hasInvalidEditId && !isInitializedInSavedState,
            notFound = hasInvalidEditId,
            title = savedStateHandle.get<String>(KEY_TITLE).orEmpty(),
            caseNumber = savedStateHandle.get<String>(KEY_CASE_NUMBER).orEmpty(),
            cnr = savedStateHandle.get<String>(KEY_CNR).orEmpty(),
            court = savedStateHandle.get<String>(KEY_COURT).orEmpty(),
            courtRoom = savedStateHandle.get<String>(KEY_COURT_ROOM).orEmpty(),
            clientName = savedStateHandle.get<String>(KEY_CLIENT_NAME).orEmpty(),
            opposingCounsel = savedStateHandle.get<String>(KEY_OPPOSING_COUNSEL).orEmpty(),
            phone = savedStateHandle.get<String>(KEY_PHONE).orEmpty(),
            stage = savedStateHandle.get<String>(KEY_STAGE).orEmpty(),
            practiceArea = if (isInitializedInSavedState) {
                PracticeArea.fromStorageKey(savedStateHandle.get<String>(KEY_PRACTICE_AREA))
            } else if (!isEditMode) {
                resolvedDefaultArea
            } else {
                null
            },
            practiceSector = if (isInitializedInSavedState) {
                val area = PracticeArea.fromStorageKey(savedStateHandle.get<String>(KEY_PRACTICE_AREA))
                area?.sector ?: PracticeSector.fromStorageKey(savedStateHandle.get<String>(KEY_PRACTICE_SECTOR))
            } else if (!isEditMode) {
                resolvedDefaultSector
            } else {
                null
            },
            isUrgent = savedStateHandle.get<Boolean>(KEY_IS_URGENT) == true,
            nextDate = savedStateHandle.get<Long>(KEY_NEXT_DATE_EPOCH_DAY)
                ?.let(LocalDate::ofEpochDay)
                ?: defaultNextDate,
            notes = savedStateHandle.get<String>(KEY_NOTES).orEmpty(),
        ),
    )
    val uiState: StateFlow<CaseFormUiState> = _uiState.asStateFlow()

    init {
        if (isEditMode && !hasInvalidEditId && !isInitializedInSavedState && caseId != null) {
            loadExistingCase(caseId)
        } else if (!isEditMode && !isInitializedInSavedState) {
            savedStateHandle[KEY_NEXT_DATE_EPOCH_DAY] = defaultNextDate.toEpochDay()
            savedStateHandle[KEY_PRACTICE_SECTOR] = resolvedDefaultSector?.storageKey.orEmpty()
            savedStateHandle[KEY_PRACTICE_AREA] = resolvedDefaultArea?.storageKey.orEmpty()
            savedStateHandle[KEY_INITIALIZED] = true
        }
    }

    fun retryLoad() {
        val id = caseId
        if (!isEditMode || id == null || id <= 0L) return
        if (_uiState.value.isLoading || _uiState.value.loadErrorRes == null) return
        _uiState.update { it.copy(isLoading = true, loadErrorRes = null) }
        loadExistingCase(id)
    }

    private fun loadExistingCase(id: Long) {
        viewModelScope.launch {
            try {
                val existing = caseRepository.getCaseById(id)
                if (existing == null) {
                    _uiState.update { it.copy(isLoading = false, notFound = true, loadErrorRes = null) }
                } else {
                    persistDraftToSavedState(
                        isClosed = existing.isClosed,
                        title = existing.title,
                        caseNumber = existing.caseNumber,
                        cnr = existing.cnr.orEmpty(),
                        court = existing.court,
                        courtRoom = existing.courtRoom,
                        clientName = existing.clientName,
                        opposingCounsel = existing.opposingCounsel,
                        phone = existing.phone.orEmpty(),
                        stage = existing.stage,
                        practiceSector = existing.resolvedSector,
                        practiceArea = existing.practiceArea,
                        isUrgent = existing.isUrgent,
                        nextDate = existing.nextDate,
                        notes = existing.notes,
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isClosed = existing.isClosed,
                            loadErrorRes = null,
                            title = existing.title,
                            caseNumber = existing.caseNumber,
                            cnr = existing.cnr.orEmpty(),
                            court = existing.court,
                            courtRoom = existing.courtRoom,
                            clientName = existing.clientName,
                            opposingCounsel = existing.opposingCounsel,
                            phone = existing.phone.orEmpty(),
                            stage = existing.stage,
                            practiceSector = existing.resolvedSector,
                            practiceArea = existing.practiceArea,
                            isUrgent = existing.isUrgent,
                            nextDate = existing.nextDate,
                            notes = existing.notes,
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

    fun onTitleChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.TITLE_MAX)
        savedStateHandle[KEY_TITLE] = filtered
        _uiState.update { it.copy(title = filtered, titleErrorRes = null, saveErrorRes = null) }
    }

    fun onCaseNumberChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.CASE_NUMBER_MAX)
        savedStateHandle[KEY_CASE_NUMBER] = filtered
        _uiState.update { it.copy(caseNumber = filtered, saveErrorRes = null) }
    }

    fun onCnrChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.CNR_MAX)
        savedStateHandle[KEY_CNR] = filtered
        _uiState.update { it.copy(cnr = filtered, saveErrorRes = null) }
    }

    fun onCourtChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.COURT_MAX)
        savedStateHandle[KEY_COURT] = filtered
        _uiState.update { it.copy(court = filtered, courtErrorRes = null, saveErrorRes = null) }
    }

    fun onCourtRoomChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.COURT_ROOM_MAX)
        savedStateHandle[KEY_COURT_ROOM] = filtered
        _uiState.update { it.copy(courtRoom = filtered, saveErrorRes = null) }
    }

    fun onClientNameChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.CLIENT_NAME_MAX)
        savedStateHandle[KEY_CLIENT_NAME] = filtered
        _uiState.update { it.copy(clientName = filtered, saveErrorRes = null) }
    }

    fun onOpposingCounselChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.OPPOSING_COUNSEL_MAX)
        savedStateHandle[KEY_OPPOSING_COUNSEL] = filtered
        _uiState.update { it.copy(opposingCounsel = filtered, saveErrorRes = null) }
    }

    fun onPhoneChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.PHONE_RAW_MAX)
        savedStateHandle[KEY_PHONE] = filtered
        _uiState.update { it.copy(phone = filtered, phoneErrorRes = null, saveErrorRes = null) }
    }

    fun onStageChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.STAGE_MAX)
        savedStateHandle[KEY_STAGE] = filtered
        _uiState.update { it.copy(stage = filtered, saveErrorRes = null) }
    }

    fun onPracticeSelected(sector: PracticeSector?, area: PracticeArea?) {
        val resolvedSector = area?.sector ?: sector
        savedStateHandle[KEY_PRACTICE_SECTOR] = resolvedSector?.storageKey.orEmpty()
        savedStateHandle[KEY_PRACTICE_AREA] = area?.storageKey.orEmpty()
        _uiState.update {
            it.copy(
                practiceSector = resolvedSector,
                practiceArea = area,
                saveErrorRes = null,
            )
        }
    }

    fun onUrgentChanged(urgent: Boolean) {
        savedStateHandle[KEY_IS_URGENT] = urgent
        _uiState.update { it.copy(isUrgent = urgent, saveErrorRes = null) }
    }

    fun onNextDateChange(date: LocalDate) {
        savedStateHandle[KEY_NEXT_DATE_EPOCH_DAY] = date.toEpochDay()
        _uiState.update { it.copy(nextDate = date, saveErrorRes = null) }
    }

    fun onNotesChange(value: String) {
        val filtered = InputSanitizer.filterTypingMultiline(value, InputLimits.NOTES_MAX)
        savedStateHandle[KEY_NOTES] = filtered
        _uiState.update { it.copy(notes = filtered, saveErrorRes = null) }
    }

    fun saveCase() {
        val current = _uiState.value
        if (current.isSaving ||
            current.savedCaseId != null ||
            current.isLoading ||
            current.notFound ||
            current.loadErrorRes != null
        ) {
            return
        }

        val cleanTitle = InputSanitizer.sanitizeSingleLine(current.title, InputLimits.TITLE_MAX)
        val cleanCaseNumber = InputSanitizer.sanitizeSingleLine(current.caseNumber, InputLimits.CASE_NUMBER_MAX)
        val cleanCourt = InputSanitizer.sanitizeSingleLine(current.court, InputLimits.COURT_MAX)
        val cleanCourtRoom = InputSanitizer.sanitizeSingleLine(current.courtRoom, InputLimits.COURT_ROOM_MAX)
        val cleanClientName = InputSanitizer.sanitizeSingleLine(current.clientName, InputLimits.CLIENT_NAME_MAX)
        val cleanOpposingCounsel = InputSanitizer.sanitizeSingleLine(current.opposingCounsel, InputLimits.OPPOSING_COUNSEL_MAX)
        val cleanCnr = InputSanitizer.sanitizeSingleLine(current.cnr, InputLimits.CNR_MAX).ifEmpty { null }
        val cleanStage = InputSanitizer.sanitizeSingleLine(current.stage, InputLimits.STAGE_MAX)
        val cleanNotes = InputSanitizer.sanitizeMultiline(current.notes, InputLimits.NOTES_MAX)

        val phoneResult = PhoneFormatter.normalize(current.phone)
        val phoneErrorRes = if (phoneResult is PhoneParseResult.Invalid) {
            R.string.error_phone_invalid
        } else {
            null
        }
        val cleanPhone = (phoneResult as? PhoneParseResult.Valid)?.normalized

        val textSpec = PracticeCatalog.formTextSpecFor(current.practiceSector, current.practiceArea)
        val titleErrorRes = if (cleanTitle.isEmpty()) textSpec.titleRequiredErrorRes else null
        val courtErrorRes = if (cleanCourt.isEmpty()) textSpec.forumRequiredErrorRes else null

        if (titleErrorRes != null ||
            courtErrorRes != null ||
            phoneErrorRes != null
        ) {
            _uiState.update {
                it.copy(
                    titleErrorRes = titleErrorRes,
                    courtErrorRes = courtErrorRes,
                    phoneErrorRes = phoneErrorRes,
                )
            }
            return
        }

        val targetId = if (isEditMode) caseId ?: 0L else 0L
        val caseToSave = LegalCase(
            id = targetId,
            title = cleanTitle,
            caseNumber = cleanCaseNumber,
            cnr = cleanCnr,
            court = cleanCourt,
            courtRoom = cleanCourtRoom,
            clientName = cleanClientName,
            opposingCounsel = cleanOpposingCounsel,
            phone = cleanPhone,
            stage = cleanStage,
            practiceSector = current.practiceArea?.sector ?: current.practiceSector,
            practiceArea = current.practiceArea,
            isUrgent = current.isUrgent,
            nextDate = current.nextDate,
            notes = cleanNotes,
        )

        _uiState.update { it.copy(isSaving = true, saveErrorRes = null) }
        viewModelScope.launch {
            try {
                val savedId = caseRepository.saveCase(caseToSave)
                _uiState.update { it.copy(isSaving = false, savedCaseId = savedId) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveErrorRes = R.string.error_save_case,
                    )
                }
            }
        }
    }

    private fun persistDraftToSavedState(
        isClosed: Boolean,
        title: String,
        caseNumber: String,
        cnr: String,
        court: String,
        courtRoom: String,
        clientName: String,
        opposingCounsel: String,
        phone: String,
        stage: String,
        practiceSector: PracticeSector?,
        practiceArea: PracticeArea?,
        isUrgent: Boolean,
        nextDate: LocalDate,
        notes: String,
    ) {
        savedStateHandle[KEY_IS_CLOSED] = isClosed
        savedStateHandle[KEY_TITLE] = title
        savedStateHandle[KEY_CASE_NUMBER] = caseNumber
        savedStateHandle[KEY_CNR] = cnr
        savedStateHandle[KEY_COURT] = court
        savedStateHandle[KEY_COURT_ROOM] = courtRoom
        savedStateHandle[KEY_CLIENT_NAME] = clientName
        savedStateHandle[KEY_OPPOSING_COUNSEL] = opposingCounsel
        savedStateHandle[KEY_PHONE] = phone
        savedStateHandle[KEY_STAGE] = stage
        savedStateHandle[KEY_PRACTICE_SECTOR] = practiceSector?.storageKey.orEmpty()
        savedStateHandle[KEY_PRACTICE_AREA] = practiceArea?.storageKey.orEmpty()
        savedStateHandle[KEY_IS_URGENT] = isUrgent
        savedStateHandle[KEY_NEXT_DATE_EPOCH_DAY] = nextDate.toEpochDay()
        savedStateHandle[KEY_NOTES] = notes
        savedStateHandle[KEY_INITIALIZED] = true
    }

    companion object {
        private const val KEY_INITIALIZED = "case_form_initialized"
        private const val KEY_IS_CLOSED = "case_form_is_closed"
        private const val KEY_TITLE = "case_form_title"
        private const val KEY_CASE_NUMBER = "case_form_case_number"
        private const val KEY_CNR = "case_form_cnr"
        private const val KEY_COURT = "case_form_court"
        private const val KEY_COURT_ROOM = "case_form_court_room"
        private const val KEY_CLIENT_NAME = "case_form_client_name"
        private const val KEY_OPPOSING_COUNSEL = "case_form_opposing_counsel"
        private const val KEY_PHONE = "case_form_phone"
        private const val KEY_STAGE = "case_form_stage"
        private const val KEY_PRACTICE_SECTOR = "case_form_practice_sector"
        private const val KEY_PRACTICE_AREA = "case_form_practice_area"
        private const val KEY_IS_URGENT = "case_form_is_urgent"
        private const val KEY_NEXT_DATE_EPOCH_DAY = "case_form_next_date_epoch_day"
        private const val KEY_NOTES = "case_form_notes"

        fun factory(
            isEditMode: Boolean,
            caseId: Long?,
            caseRepository: CaseRepository,
            clock: Clock = Clock.systemDefaultZone(),
            initialPracticeSector: PracticeSector? = null,
            initialPracticeArea: PracticeArea? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T {
                return CaseFormViewModel(
                    isEditMode = isEditMode,
                    caseId = caseId,
                    caseRepository = caseRepository,
                    savedStateHandle = extras.createSavedStateHandle(),
                    clock = clock,
                    initialPracticeSector = initialPracticeSector,
                    initialPracticeArea = initialPracticeArea,
                ) as T
            }
        }
    }
}
