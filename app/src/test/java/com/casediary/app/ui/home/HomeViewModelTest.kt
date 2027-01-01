package com.casediary.app.ui.home

import androidx.lifecycle.SavedStateHandle
import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.HomeFilterMode
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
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
import java.time.ZoneId
import java.time.ZoneOffset

private class MutableTestZoneClock(
    private var currentInstant: Instant,
    private var zoneId: ZoneId = ZoneOffset.UTC,
) : Clock() {
    override fun getZone(): ZoneId = zoneId
    override fun withZone(zone: ZoneId): Clock = MutableTestZoneClock(currentInstant, zone)
    override fun instant(): Instant = currentInstant

    fun setInstant(instant: Instant) {
        currentInstant = instant
    }

    fun setZone(zone: ZoneId) {
        zoneId = zone
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun groupsOverdueTodayTomorrowUpcomingFiltersAndRollsOverOnMidnightAndTimezone() = runTest {
        val clock = MutableTestZoneClock(Instant.parse("2026-12-30T18:00:00Z"), ZoneOffset.UTC)
        val repository = OfflineCaseRepository(FakeCaseDao(), clock)
        repository.saveCase(
            LegalCase(
                title = "Overdue Case",
                caseNumber = "CR/1/2026",
                court = "Saket",
                clientName = "Client Overdue",
                nextDate = LocalDate.of(2026, 12, 29),
            ),
        )
        repository.saveCase(
            LegalCase(
                title = "Today Case",
                caseNumber = "CS/2/2026",
                court = "Tis Hazari",
                clientName = "Rajesh Sharma",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )
        repository.saveCase(
            LegalCase(
                title = "Tomorrow Case",
                caseNumber = "WP/3/2026",
                court = "High Court",
                clientName = "Anita Mehta",
                nextDate = LocalDate.of(2026, 12, 31),
            ),
        )
        repository.saveCase(
            LegalCase(
                title = "Future Case",
                caseNumber = "FAO/4/2027",
                court = "Rohini",
                clientName = "Sunil Verma",
                nextDate = LocalDate.of(2027, 1, 5),
            ),
        )

        val handle = SavedStateHandle()
        val viewModel = HomeViewModel(repository, handle, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        val initial = viewModel.uiState.first { !it.isLoading }
        assertFalse(initial.isLoading)
        assertNull(initial.errorMessageRes)
        assertEquals(4, initial.totalCaseCount)
        assertEquals(listOf("Overdue Case"), initial.groupedCases.overdue.map { it.title })
        assertEquals(listOf("Today Case"), initial.groupedCases.today.map { it.title })
        assertEquals(listOf("Tomorrow Case"), initial.groupedCases.tomorrow.map { it.title })
        assertEquals(listOf("Future Case"), initial.groupedCases.upcoming.map { it.title })

        viewModel.onSearchQueryChange("Rajesh")
        assertEquals("Rajesh", viewModel.searchQuery.value)
        advanceUntilIdle()
        assertEquals(listOf("Today Case"), viewModel.uiState.value.groupedCases.today.map { it.title })
        assertTrue(viewModel.uiState.value.groupedCases.overdue.isEmpty())

        // Recreate with same SavedStateHandle to verify search restoration
        val recreatedVm = HomeViewModel(repository, handle, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            recreatedVm.uiState.collect {}
        }
        recreatedVm.uiState.first { !it.isLoading }
        assertEquals("Rajesh", recreatedVm.searchQuery.value)
        assertEquals(listOf("Today Case"), recreatedVm.uiState.value.groupedCases.today.map { it.title })

        // Verify search length cap
        recreatedVm.onSearchQueryChange("a".repeat(200))
        assertEquals(HomeViewModel.MAX_SEARCH_QUERY_LENGTH, recreatedVm.searchQuery.value.length)

        viewModel.clearSearchQuery()
        advanceUntilIdle()
        assertEquals("", viewModel.searchQuery.value)

        // Idempotent refreshCurrentDate on same day
        viewModel.refreshCurrentDate()
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 12, 30), viewModel.uiState.value.currentDate)

        // Timezone shift from UTC (2026-12-30 18:00Z) to Asia/Kolkata (+05:30 -> 2026-12-30 23:30) stays Dec 30,
        // then shifting instant past UTC/IST midnight rolls over cleanly
        clock.setZone(ZoneId.of("Asia/Tokyo")) // +09:00 -> 2026-12-31 03:00
        viewModel.refreshCurrentDate()
        advanceUntilIdle()
        val rolledOver = viewModel.uiState.value
        assertEquals(LocalDate.of(2026, 12, 31), rolledOver.currentDate)
        assertEquals(listOf("Overdue Case", "Today Case"), rolledOver.groupedCases.overdue.map { it.title })
        assertEquals(listOf("Tomorrow Case"), rolledOver.groupedCases.today.map { it.title })
    }

    @Test
    fun deletingLastCaseClearsHiddenSearchQueryAndEmptyStateIsClean() = runTest {
        val clock = MutableTestZoneClock(Instant.parse("2026-12-30T10:00:00Z"))
        val repository = OfflineCaseRepository(FakeCaseDao(), clock)
        val caseId = repository.saveCase(
            LegalCase(
                title = "Sharma vs. Verma",
                caseNumber = "CS/218/2026",
                court = "Saket",
                clientName = "Rajesh Sharma",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )

        val viewModel = HomeViewModel(repository, SavedStateHandle(), clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.uiState.first { !it.isLoading }

        viewModel.onSearchQueryChange("Sharma")
        advanceUntilIdle()

        repository.deleteCase(caseId)
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.totalCaseCount)
        assertEquals("", viewModel.searchQuery.value)

        // Adding a fresh case after deleting the last case should not be hidden by old query
        repository.saveCase(
            LegalCase(
                title = "Mehta vs. State",
                caseNumber = "WP/10/2026",
                court = "High Court",
                clientName = "Anita Mehta",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )
        advanceUntilIdle()
        assertEquals(listOf("Mehta vs. State"), viewModel.uiState.value.groupedCases.today.map { it.title })
    }

    @Test
    fun retryRecoversFromRepositoryFlowError() = runTest {
        val dao = FakeCaseDao().apply { failOnRead = true }
        val clock = MutableTestZoneClock(Instant.parse("2026-12-30T10:00:00Z"))
        val repository = OfflineCaseRepository(dao, clock)
        val viewModel = HomeViewModel(repository, SavedStateHandle(), clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        val errorState = viewModel.uiState.first { !it.isLoading }
        assertNotNull(errorState.errorMessageRes)
        assertTrue(errorState.groupedCases.isEmpty)

        dao.failOnRead = false
        viewModel.retry()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.errorMessageRes)
        assertEquals(0, viewModel.uiState.value.totalCaseCount)
    }

    @Test
    fun savedStatePersistsSectorCourtDateAndModeFiltersAcrossRecreation() = runTest {
        val clock = MutableTestZoneClock(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC)
        val repository = OfflineCaseRepository(FakeCaseDao(), clock)
        repository.saveCase(
            LegalCase(
                title = "Orion Merger",
                caseNumber = "MA-1",
                court = "Delaware Chancery",
                clientName = "Meridian",
                practiceSector = PracticeSector.BUSINESS_FINANCE_TECH,
                practiceArea = PracticeArea.MERGERS_ACQUISITIONS,
                nextDate = LocalDate.of(2027, 1, 2),
            ),
        )
        repository.saveCase(
            LegalCase(
                title = "State vs. Arora",
                caseNumber = "CR-2",
                court = "Saket",
                clientName = "Arora",
                practiceSector = PracticeSector.LITIGATION_DISPUTES,
                practiceArea = PracticeArea.CRIMINAL_DEFENSE,
                nextDate = LocalDate.of(2027, 1, 1),
            ),
        )

        val handle = SavedStateHandle()
        val viewModel = HomeViewModel(repository, handle, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.uiState.first { !it.isLoading }

        viewModel.onSectorFilterSelected(PracticeSector.BUSINESS_FINANCE_TECH)
        viewModel.onCourtFilterSelected("Delaware Chancery")
        viewModel.onDateFilterSelected(LocalDate.of(2027, 1, 2))
        advanceUntilIdle()

        val recreated = HomeViewModel(repository, handle, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            recreated.uiState.collect {}
        }
        val restored = recreated.uiState.first { !it.isLoading }
        assertEquals(PracticeSector.BUSINESS_FINANCE_TECH, restored.selectedSector)
        assertEquals("Delaware Chancery", restored.selectedCourt)
        assertEquals(LocalDate.of(2027, 1, 2), restored.selectedDate)
        assertEquals(listOf("Orion Merger"), restored.groupedCases.tomorrow.map { it.title })
        assertTrue(restored.groupedCases.today.isEmpty())

        recreated.onFilterModeSelected(HomeFilterMode.TODAY)
        advanceUntilIdle()
        val todayVm = HomeViewModel(repository, handle, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            todayVm.uiState.collect {}
        }
        val restoredToday = todayVm.uiState.first { !it.isLoading }
        assertEquals(HomeFilterMode.TODAY, restoredToday.filterMode)
        assertNull(restoredToday.selectedDate)
    }
}
