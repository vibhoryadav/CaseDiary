package com.casediary.app.ui.cases

import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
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
class CaseListViewModelTest {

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
    fun emitsEmptyListWhenNoCasesExist() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val viewModel = CaseListViewModel(repository)

        val state = viewModel.uiState.first { !it.isLoading }
        assertTrue(state.cases.isEmpty())
        assertNull(state.errorMessage)
    }

    @Test
    fun emitsCasesSortedByNextDateAscending() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        repository.saveCase(
            LegalCase(
                title = "Later Case",
                caseNumber = "CS/2/2027",
                court = "Saket",
                clientName = "Client B",
                nextDate = LocalDate.of(2027, 2, 1),
            ),
        )
        repository.saveCase(
            LegalCase(
                title = "Earlier Case",
                caseNumber = "CS/1/2027",
                court = "Tis Hazari",
                clientName = "Client A",
                nextDate = LocalDate.of(2027, 1, 5),
            ),
        )

        val viewModel = CaseListViewModel(repository)
        val state = viewModel.uiState.first { !it.isLoading }

        assertFalse(state.isLoading)
        assertEquals(listOf("Earlier Case", "Later Case"), state.cases.map { it.title })
    }

    @Test
    fun surfacesErrorWhenFlowFails() = runTest {
        val dao = FakeCaseDao().apply { failOnRead = true }
        val repository = OfflineCaseRepository(dao, fixedClock)
        val viewModel = CaseListViewModel(repository)

        val state = viewModel.uiState.first { !it.isLoading }
        assertNotNull(state.errorMessage)
        assertTrue(state.cases.isEmpty())
    }
}
