package com.casediary.app.ui.settings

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
class SettingsViewModelTest {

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
    fun deleteAllDataClearsCasesAndHearingsAndEmitsOneShotFeedback() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val id = repository.saveCase(
            LegalCase(
                title = "Sharma vs. Verma",
                caseNumber = "CS/218/2026",
                court = "Saket",
                clientName = "Rajesh Sharma",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )
        repository.recordHearingUpdate(id, "Adjourned", LocalDate.of(2027, 1, 10))

        val viewModel = SettingsViewModel(repository)
        val events = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.feedbackEvents.collect { events.add(it) }
        }

        viewModel.deleteAllData()
        viewModel.deleteAllData()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeletingAll)
        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(listOf("All data deleted."), events)
        assertTrue(repository.observeCasesSortedByDate().first().isEmpty())
        assertTrue(repository.observeHearingsForCase(id).first().isEmpty())
    }

    @Test
    fun deleteAllFailureSurfacesErrorAndClearResetsIt() = runTest {
        val dao = FakeCaseDao().apply { failOnDelete = true }
        val repository = OfflineCaseRepository(dao, fixedClock)
        val viewModel = SettingsViewModel(repository)

        viewModel.deleteAllData()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeletingAll)
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearError()
        assertNull(viewModel.uiState.value.errorMessage)
    }
}
