package com.casediary.app.ui.cases

import androidx.lifecycle.SavedStateHandle
import com.casediary.app.R
import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CaseFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun blankRequiredFieldsSetErrorsAndDoNotSave() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val viewModel = CaseFormViewModel(
            isEditMode = false,
            caseId = null,
            caseRepository = repository,
            savedStateHandle = SavedStateHandle(),
            clock = fixedClock,
        )

        viewModel.saveCase()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.titleErrorRes)
        assertNotNull(state.courtErrorRes)
        assertNull(state.phoneErrorRes)
        assertNull(state.savedCaseId)
        assertTrue(repository.observeCasesSortedByDate().first().isEmpty())
    }

    @Test
    fun saveWithOnlyRequiredTitleCourtAndDateSucceedsWithEmptyOptionalFields() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val viewModel = CaseFormViewModel(
            isEditMode = false,
            caseId = null,
            caseRepository = repository,
            savedStateHandle = SavedStateHandle(),
            clock = fixedClock,
        )

        viewModel.onTitleChange("  Verma vs. Municipal Corp  ")
        viewModel.onCourtChange("  High Court of Delhi ")
        viewModel.onNextDateChange(LocalDate.of(2027, 1, 20))
        viewModel.saveCase()
        advanceUntilIdle()

        val savedId = viewModel.uiState.value.savedCaseId!!
        val saved = repository.getCaseById(savedId)!!
        assertEquals("Verma vs. Municipal Corp", saved.title)
        assertEquals("High Court of Delhi", saved.court)
        assertEquals("", saved.caseNumber)
        assertNull(saved.cnr)
        assertEquals("", saved.clientName)
        assertNull(saved.phone)
        assertEquals("", saved.notes)
        assertFalse(viewModel.uiState.value.hasOptionalDetails)
    }

    @Test
    fun saveTrimsInputsNormalizesBlankOptionalsAndPreventsDuplicateSubmit() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val viewModel = CaseFormViewModel(
            isEditMode = false,
            caseId = null,
            caseRepository = repository,
            savedStateHandle = SavedStateHandle(),
            clock = fixedClock,
        )

        viewModel.onTitleChange("  Sharma vs. Verma  ")
        viewModel.onCaseNumberChange("  CS/218/2026  ")
        viewModel.onCnrChange("   ")
        viewModel.onCourtChange("  District Court, Saket ")
        viewModel.onClientNameChange(" Rajesh Sharma ")
        viewModel.onPhoneChange("  ")
        viewModel.onNextDateChange(LocalDate.of(2027, 1, 12))
        viewModel.onNotesChange("  Carry vakalatnama  ")

        viewModel.saveCase()
        advanceUntilIdle()
        viewModel.saveCase()
        advanceUntilIdle()

        assertEquals(1, dao.insertCalls)
        val savedId = viewModel.uiState.value.savedCaseId!!
        val saved = repository.getCaseById(savedId)!!
        assertEquals("Sharma vs. Verma", saved.title)
        assertEquals("CS/218/2026", saved.caseNumber)
        assertNull(saved.cnr)
        assertEquals("District Court, Saket", saved.court)
        assertEquals("Rajesh Sharma", saved.clientName)
        assertNull(saved.phone)
        assertEquals(LocalDate.of(2027, 1, 12), saved.nextDate)
        assertEquals("Carry vakalatnama", saved.notes)
    }

    @Test
    fun editModeSavesChangesClearsOptionalFieldsAndPreservesCreatedAt() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val existingId = repository.saveCase(
            LegalCase(
                title = "Old Title",
                caseNumber = "CR/10/2026",
                cnr = "DLCT010012342026",
                court = "Tis Hazari",
                clientName = "Meera Nair",
                phone = "9810098100",
                nextDate = LocalDate.of(2027, 1, 18),
                notes = "Initial note",
            ),
        )

        val viewModel = CaseFormViewModel(
            isEditMode = true,
            caseId = existingId,
            caseRepository = repository,
            savedStateHandle = SavedStateHandle(),
            clock = fixedClock,
        )
        advanceUntilIdle()

        viewModel.onCourtChange("High Court of Delhi")
        viewModel.onCnrChange("")
        viewModel.onPhoneChange("  ")
        viewModel.saveCase()
        advanceUntilIdle()

        assertEquals(existingId, viewModel.uiState.value.savedCaseId)
        val updated = repository.getCaseById(existingId)!!
        assertEquals("High Court of Delhi", updated.court)
        assertNull(updated.cnr)
        assertNull(updated.phone)
        assertEquals(fixedClock.millis(), updated.createdAtEpochMillis)
    }

    @Test
    fun editModeLoadErrorBlocksSaveAndRetryRecovers() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val existingId = repository.saveCase(
            LegalCase(
                title = "State vs. Kumar",
                caseNumber = "CR/10/2026",
                court = "Tis Hazari",
                clientName = "Ajay Kumar",
                nextDate = LocalDate.of(2027, 1, 18),
            ),
        )
        dao.failOnRead = true

        val viewModel = CaseFormViewModel(
            isEditMode = true,
            caseId = existingId,
            caseRepository = repository,
            savedStateHandle = SavedStateHandle(),
            clock = fixedClock,
        )
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.loadErrorRes)
        assertFalse(viewModel.uiState.value.notFound)
        viewModel.saveCase()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.savedCaseId)

        dao.failOnRead = false
        viewModel.retryLoad()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.loadErrorRes)
        assertEquals("State vs. Kumar", viewModel.uiState.value.title)
    }

    @Test
    fun editModeWithInvalidIdSetsNotFound() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val viewModel = CaseFormViewModel(
            isEditMode = true,
            caseId = -1L,
            caseRepository = repository,
            savedStateHandle = SavedStateHandle(),
            clock = fixedClock,
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isEditMode)
        assertTrue(viewModel.uiState.value.notFound)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun editModeLoadsExistingCaseAndSavedStatePreservesDraftAcrossRecreation() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val existingId = repository.saveCase(
            LegalCase(
                title = "Old Title",
                caseNumber = "CR/10/2026",
                court = "Tis Hazari",
                clientName = "Meera Nair",
                nextDate = LocalDate.of(2027, 1, 18),
            ),
        )

        val handle = SavedStateHandle()
        val initialVm = CaseFormViewModel(true, existingId, repository, handle, fixedClock)
        advanceUntilIdle()
        assertEquals("Old Title", initialVm.uiState.value.title)

        initialVm.onTitleChange("Edited Draft Title")

        val recreatedVm = CaseFormViewModel(true, existingId, repository, handle, fixedClock)
        advanceUntilIdle()
        assertEquals("Edited Draft Title", recreatedVm.uiState.value.title)
    }

    @Test
    fun invalidPhoneInsideMoreDetailsFailsSaveEvenWhenCaseNumberAndClientNameAreEmpty() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val viewModel = CaseFormViewModel(
            isEditMode = false,
            caseId = null,
            caseRepository = repository,
            savedStateHandle = SavedStateHandle(),
            clock = fixedClock,
        )

        viewModel.onTitleChange("Sharma vs. Verma")
        viewModel.onCourtChange("Saket")
        viewModel.onPhoneChange("not-a-phone")
        viewModel.saveCase()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.phoneErrorRes)
        assertNull(viewModel.uiState.value.savedCaseId)

        viewModel.onPhoneChange("098100-12345")
        assertNull(viewModel.uiState.value.phoneErrorRes)
        viewModel.saveCase()
        advanceUntilIdle()

        val savedId = viewModel.uiState.value.savedCaseId!!
        val saved = repository.getCaseById(savedId)!!
        assertEquals("+919810012345", saved.phone)
        assertEquals("", saved.caseNumber)
        assertEquals("", saved.clientName)
    }

    @Test
    fun practiceProfilePreFillsRestoresAcrossSavedStateAndAdaptsValidationErrors() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val handle = SavedStateHandle()
        val viewModel = CaseFormViewModel(
            isEditMode = false,
            caseId = null,
            caseRepository = repository,
            savedStateHandle = handle,
            clock = fixedClock,
            initialPracticeSector = PracticeSector.BUSINESS_FINANCE_TECH,
            initialPracticeArea = PracticeArea.MERGERS_ACQUISITIONS,
        )

        assertEquals(PracticeSector.BUSINESS_FINANCE_TECH, viewModel.uiState.value.practiceSector)
        assertEquals(PracticeArea.MERGERS_ACQUISITIONS, viewModel.uiState.value.practiceArea)

        // Blank submit produces Business/Corporate error strings
        viewModel.saveCase()
        advanceUntilIdle()
        assertEquals(R.string.error_matter_title_required, viewModel.uiState.value.titleErrorRes)
        assertEquals(R.string.error_authority_forum_required, viewModel.uiState.value.courtErrorRes)

        viewModel.onPracticeSelected(PracticeSector.GOVERNMENT_PUBLIC_REGULATORY, PracticeArea.ADMIRALTY_MARITIME)

        val recreated = CaseFormViewModel(
            isEditMode = false,
            caseId = null,
            caseRepository = repository,
            savedStateHandle = handle,
            clock = fixedClock,
        )
        assertEquals(PracticeSector.GOVERNMENT_PUBLIC_REGULATORY, recreated.uiState.value.practiceSector)
        assertEquals(PracticeArea.ADMIRALTY_MARITIME, recreated.uiState.value.practiceArea)

        recreated.onTitleChange("Cargo Vessel Lien")
        recreated.onCourtChange("Admiralty Tribunal")
        recreated.saveCase()
        advanceUntilIdle()

        val saved = repository.getCaseById(recreated.uiState.value.savedCaseId!!)!!
        assertEquals(PracticeSector.GOVERNMENT_PUBLIC_REGULATORY, saved.resolvedSector)
        assertEquals(PracticeArea.ADMIRALTY_MARITIME, saved.practiceArea)
    }
}
