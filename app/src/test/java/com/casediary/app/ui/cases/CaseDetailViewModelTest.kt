package com.casediary.app.ui.cases

import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class CaseDetailViewModelTest {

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
    fun deleteExistingCaseSetsIsDeletedAndIgnoresSecondCall() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "State vs. Kumar",
                caseNumber = "CR/44/2026",
                court = "Rohini Courts",
                clientName = "Ramesh Kumar",
                nextDate = LocalDate.of(2027, 1, 10),
            ),
        )

        val viewModel = CaseDetailViewModel(caseId, repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        val loaded = viewModel.uiState.first { it.caseItem != null }
        assertEquals("State vs. Kumar", loaded.caseItem?.title)

        viewModel.deleteCase()
        advanceUntilIdle()
        viewModel.deleteCase()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isDeleted)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun deleteMissingCaseSurfacesErrorAndClearErrorResetsIt() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val viewModel = CaseDetailViewModel(999L, repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.uiState.first { !it.isLoading }

        viewModel.deleteCase()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeleted)
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun deleteFailureAndReadFlowFailureSurfaceErrorsWithoutCrashing() = runTest {
        val dao = FakeCaseDao()
        val repository = OfflineCaseRepository(dao, fixedClock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "Verma vs. State",
                caseNumber = "CR/50/2026",
                court = "Saket",
                clientName = "Sunil Verma",
                nextDate = LocalDate.of(2027, 1, 15),
            ),
        )

        val viewModel = CaseDetailViewModel(caseId, repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.uiState.first { it.caseItem != null }

        dao.failOnDelete = true
        viewModel.deleteCase()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)

        dao.failOnRead = true
        val failingVm = CaseDetailViewModel(caseId, repository)
        val errorState = failingVm.uiState.first { !it.isLoading }
        assertNotNull(errorState.errorMessage)
    }
}
