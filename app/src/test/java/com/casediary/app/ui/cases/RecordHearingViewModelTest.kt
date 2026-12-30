package com.casediary.app.ui.cases

import androidx.lifecycle.SavedStateHandle
import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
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
class RecordHearingViewModelTest {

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
    fun loadsOldHearingDateValidatesSummarySavesOnceAndCapsLength() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "Sharma vs. Verma",
                caseNumber = "CS/218/2026",
                court = "Saket",
                clientName = "Rajesh Sharma",
                nextDate = LocalDate.of(2026, 12, 28),
            ),
        )

        val handle = SavedStateHandle()
        val viewModel = RecordHearingViewModel(caseId, repository, handle, fixedClock)
        advanceUntilIdle()

        assertEquals(LocalDate.of(2026, 12, 28), viewModel.uiState.value.hearingDate)
        assertEquals(LocalDate.of(2027, 1, 6), viewModel.uiState.value.nextDate)

        // Blank summary fails validation
        viewModel.saveHearing()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.summaryErrorRes)
        assertFalse(viewModel.uiState.value.isSaved)

        // Verify length cap
        viewModel.onSummaryChange("x".repeat(2500))
        assertEquals(RecordHearingViewModel.MAX_SUMMARY_LENGTH, viewModel.uiState.value.summary.length)

        // Draft persists in SavedStateHandle across recreation
        viewModel.onSummaryChange("Arguments heard")
        viewModel.onNextDateChange(LocalDate.of(2027, 1, 20))
        val recreatedVm = RecordHearingViewModel(caseId, repository, handle, fixedClock)
        advanceUntilIdle()
        assertEquals("Arguments heard", recreatedVm.uiState.value.summary)
        assertEquals(LocalDate.of(2027, 1, 20), recreatedVm.uiState.value.nextDate)

        recreatedVm.saveHearing()
        recreatedVm.saveHearing()
        advanceUntilIdle()

        assertTrue(recreatedVm.uiState.value.isSaved)
        val updatedCase = repository.getCaseById(caseId)!!
        assertEquals(LocalDate.of(2027, 1, 20), updatedCase.nextDate)
        val history = repository.observeHearingsForCase(caseId).first()
        assertEquals(1, history.size)
        assertEquals(LocalDate.of(2026, 12, 28), history.first().hearingDate)
        assertEquals("Arguments heard", history.first().summary)
    }

    @Test
    fun saveFailurePathsSurfaceErrorWithoutMarkingSaved() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "Verma vs. State",
                caseNumber = "CR/20/2026",
                court = "Saket",
                clientName = "Sunil Verma",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )

        val viewModel = RecordHearingViewModel(caseId, repository, SavedStateHandle(), fixedClock)
        advanceUntilIdle()
        viewModel.onSummaryChange("Witness cross-examined")

        // Exception during save
        dao.failOnSave = true
        viewModel.saveHearing()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSaved)
        assertNotNull(viewModel.uiState.value.saveErrorRes)

        // Underlying case deleted before save -> recordHearingUpdate returns false
        dao.failOnSave = false
        repository.deleteCase(caseId)
        viewModel.saveHearing()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSaved)
        assertNotNull(viewModel.uiState.value.saveErrorRes)
    }

    @Test
    fun closedCaseAndMissingCaseAreBlockedFromRecording() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val closedId = repository.saveCase(
            LegalCase(
                title = "Closed Matter",
                caseNumber = "CR/9/2026",
                court = "Tis Hazari",
                clientName = "Meera Nair",
                nextDate = LocalDate.of(2026, 12, 20),
            ),
        )
        repository.closeCase(closedId, "Disposed")

        val closedVm = RecordHearingViewModel(closedId, repository, SavedStateHandle(), fixedClock)
        advanceUntilIdle()
        assertTrue(closedVm.uiState.value.isClosed)
        closedVm.onSummaryChange("Attempt")
        closedVm.saveHearing()
        advanceUntilIdle()
        assertFalse(closedVm.uiState.value.isSaved)

        val invalidVm = RecordHearingViewModel(-1L, repository, SavedStateHandle(), fixedClock)
        advanceUntilIdle()
        assertTrue(invalidVm.uiState.value.notFound)
    }

    @Test
    fun loadErrorAllowsRetryRecovery() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "State vs. Kumar",
                caseNumber = "CR/5/2026",
                court = "Rohini",
                clientName = "Ajay Kumar",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )
        dao.failOnRead = true

        val viewModel = RecordHearingViewModel(caseId, repository, SavedStateHandle(), fixedClock)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.loadErrorRes)

        dao.failOnRead = false
        viewModel.retryLoad()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.loadErrorRes)
        assertEquals("State vs. Kumar", viewModel.uiState.value.caseTitle)
    }
}
