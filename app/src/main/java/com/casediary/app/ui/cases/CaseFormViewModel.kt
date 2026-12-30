package com.casediary.app.ui.cases

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.domain.model.LegalCase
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
    val loadError: String? = null,
    val title: String = "",
    val caseNumber: String = "",
    val cnr: String = "",
    val court: String = "",
    val clientName: String = "",
    val phone: String = "",
    val nextDate: LocalDate = LocalDate.ofEpochDay(0L),
    val notes: String = "",
    val titleError: String? = null,
    val caseNumberError: String? = null,
    val courtError: String? = null,
    val clientNameError: String? = null,
    val phoneError: String? = null,
    val saveError: String? = null,
)

class CaseFormViewModel(
    private val isEditMode: Boolean,
    private val caseId: Long?,
    private val caseRepository: CaseRepository,
    private val savedStateHandle: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val defaultNextDate = LocalDate.now(clock).plusDays(1)
    private val isInitializedInSavedState = savedStateHandle.get<Boolean>(KEY_INITIALIZED) == true
    private val hasInvalidEditId = isEditMode && (caseId == null || caseId <= 0L)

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
            clientName = savedStateHandle.get<String>(KEY_CLIENT_NAME).orEmpty(),
            phone = savedStateHandle.get<String>(KEY_PHONE).orEmpty(),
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
            savedStateHandle[KEY_INITIALIZED] = true
        }
    }

    fun retryLoad() {
        val id = caseId
        if (!isEditMode || id == null || id <= 0L) return
        if (_uiState.value.isLoading || _uiState.value.loadError == null) return
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        loadExistingCase(id)
    }

    private fun loadExistingCase(id: Long) {
        viewModelScope.launch {
            try {
                val existing = caseRepository.getCaseById(id)
                if (existing == null) {
                    _uiState.update { it.copy(isLoading = false, notFound = true, loadError = null) }
                } else {
                    persistDraftToSavedState(
                        isClosed = existing.isClosed,
                        title = existing.title,
                        caseNumber = existing.caseNumber,
                        cnr = existing.cnr.orEmpty(),
                        court = existing.court,
                        clientName = existing.clientName,
                        phone = existing.phone.orEmpty(),
                        nextDate = existing.nextDate,
                        notes = existing.notes,
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isClosed = existing.isClosed,
                            loadError = null,
                            title = existing.title,
                            caseNumber = existing.caseNumber,
                            cnr = existing.cnr.orEmpty(),
                            court = existing.court,
                            clientName = existing.clientName,
                            phone = existing.phone.orEmpty(),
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
                        loadError = "Unable to load case details.",
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.TITLE_MAX)
        savedStateHandle[KEY_TITLE] = filtered
        _uiState.update { it.copy(title = filtered, titleError = null, saveError = null) }
    }

    fun onCaseNumberChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.CASE_NUMBER_MAX)
        savedStateHandle[KEY_CASE_NUMBER] = filtered
        _uiState.update { it.copy(caseNumber = filtered, caseNumberError = null, saveError = null) }
    }

    fun onCnrChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.CNR_MAX)
        savedStateHandle[KEY_CNR] = filtered
        _uiState.update { it.copy(cnr = filtered, saveError = null) }
    }

    fun onCourtChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.COURT_MAX)
        savedStateHandle[KEY_COURT] = filtered
        _uiState.update { it.copy(court = filtered, courtError = null, saveError = null) }
    }

    fun onClientNameChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.CLIENT_NAME_MAX)
        savedStateHandle[KEY_CLIENT_NAME] = filtered
        _uiState.update { it.copy(clientName = filtered, clientNameError = null, saveError = null) }
    }

    fun onPhoneChange(value: String) {
        val filtered = InputSanitizer.filterTypingSingleLine(value, InputLimits.PHONE_RAW_MAX)
        savedStateHandle[KEY_PHONE] = filtered
        _uiState.update { it.copy(phone = filtered, phoneError = null, saveError = null) }
    }

    fun onNextDateChange(date: LocalDate) {
        savedStateHandle[KEY_NEXT_DATE_EPOCH_DAY] = date.toEpochDay()
        _uiState.update { it.copy(nextDate = date, saveError = null) }
    }

    fun onNotesChange(value: String) {
        val filtered = InputSanitizer.filterTypingMultiline(value, InputLimits.NOTES_MAX)
        savedStateHandle[KEY_NOTES] = filtered
        _uiState.update { it.copy(notes = filtered, saveError = null) }
    }

    fun saveCase() {
        val current = _uiState.value
        if (current.isSaving ||
            current.savedCaseId != null ||
            current.isLoading ||
            current.notFound ||
            current.loadError != null
        ) {
            return
        }

        val cleanTitle = InputSanitizer.sanitizeSingleLine(current.title, InputLimits.TITLE_MAX)
        val cleanCaseNumber = InputSanitizer.sanitizeSingleLine(current.caseNumber, InputLimits.CASE_NUMBER_MAX)
        val cleanCourt = InputSanitizer.sanitizeSingleLine(current.court, InputLimits.COURT_MAX)
        val cleanClientName = InputSanitizer.sanitizeSingleLine(current.clientName, InputLimits.CLIENT_NAME_MAX)
        val cleanCnr = InputSanitizer.sanitizeSingleLine(current.cnr, InputLimits.CNR_MAX).ifEmpty { null }
        val cleanNotes = InputSanitizer.sanitizeMultiline(current.notes, InputLimits.NOTES_MAX)

        val phoneResult = PhoneFormatter.normalize(current.phone)
        val phoneError = if (phoneResult is PhoneParseResult.Invalid) {
            "Enter a valid phone number (e.g. 9810012345 or +91 98100 12345)."
        } else {
            null
        }
        val cleanPhone = (phoneResult as? PhoneParseResult.Valid)?.normalized

        val titleError = if (cleanTitle.isEmpty()) "Case title is required." else null
        val caseNumberError = if (cleanCaseNumber.isEmpty()) "Case number is required." else null
        val courtError = if (cleanCourt.isEmpty()) "Court name is required." else null
        val clientNameError = if (cleanClientName.isEmpty()) "Client name is required." else null

        if (titleError != null ||
            caseNumberError != null ||
            courtError != null ||
            clientNameError != null ||
            phoneError != null
        ) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    caseNumberError = caseNumberError,
                    courtError = courtError,
                    clientNameError = clientNameError,
                    phoneError = phoneError,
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
            clientName = cleanClientName,
            phone = cleanPhone,
            nextDate = current.nextDate,
            notes = cleanNotes,
        )

        _uiState.update { it.copy(isSaving = true, saveError = null) }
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
                        saveError = "Could not save the case. Please try again.",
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
        clientName: String,
        phone: String,
        nextDate: LocalDate,
        notes: String,
    ) {
        savedStateHandle[KEY_IS_CLOSED] = isClosed
        savedStateHandle[KEY_TITLE] = title
        savedStateHandle[KEY_CASE_NUMBER] = caseNumber
        savedStateHandle[KEY_CNR] = cnr
        savedStateHandle[KEY_COURT] = court
        savedStateHandle[KEY_CLIENT_NAME] = clientName
        savedStateHandle[KEY_PHONE] = phone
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
        private const val KEY_CLIENT_NAME = "case_form_client_name"
        private const val KEY_PHONE = "case_form_phone"
        private const val KEY_NEXT_DATE_EPOCH_DAY = "case_form_next_date_epoch_day"
        private const val KEY_NOTES = "case_form_notes"

        fun factory(
            isEditMode: Boolean,
            caseId: Long?,
            caseRepository: CaseRepository,
            clock: Clock = Clock.systemDefaultZone(),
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
                ) as T
            }
        }
    }
}
