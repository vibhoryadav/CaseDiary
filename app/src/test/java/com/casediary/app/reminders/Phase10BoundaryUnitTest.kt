package com.casediary.app.reminders

import androidx.lifecycle.SavedStateHandle
import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.CaseGrouping
import com.casediary.app.domain.model.CaseScheduleGroup
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.ui.home.HomeViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private class SwitchableClock(
    private var instantValue: Instant,
    private val zoneId: ZoneId,
) : Clock() {
    override fun getZone(): ZoneId = zoneId
    override fun withZone(zone: ZoneId): Clock = SwitchableClock(instantValue, zone)
    override fun instant(): Instant = instantValue

    fun advanceTo(nextInstant: Instant) {
        instantValue = nextInstant
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class Phase10BoundaryUnitTest {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun homeGroupingAndReminderDelayRollCleanlyAcrossMidnightAndMonthEnds() = runTest {
        // 31 Jan 2027 23:59:55 IST -> 5 seconds later is 01 Feb 2027 00:00:00 IST
        val preMidnightIst = ZonedDateTime.of(2027, 1, 31, 23, 59, 55, 0, istZone).toInstant()
        val postMidnightIst = ZonedDateTime.of(2027, 2, 1, 0, 0, 5, 0, istZone).toInstant()
        val clock = SwitchableClock(preMidnightIst, istZone)

        val repo = OfflineCaseRepository(FakeCaseDao(), clock)
        repo.saveCase(
            LegalCase(
                title = "Jan End Case",
                caseNumber = "CS/31/2027",
                court = "Patiala House",
                clientName = "Rohan Das",
                nextDate = LocalDate.of(2027, 1, 31),
            ),
        )
        repo.saveCase(
            LegalCase(
                title = "Feb Start Case",
                caseNumber = "CS/01/2027",
                court = "Saket",
                clientName = "Meera Nair",
                nextDate = LocalDate.of(2027, 2, 1),
            ),
        )
        repo.saveCase(
            LegalCase(
                title = "Feb Two Case",
                caseNumber = "CS/02/2027",
                court = "High Court",
                clientName = "Anil Joshi",
                nextDate = LocalDate.of(2027, 2, 2),
            ),
        )

        val vm = HomeViewModel(repo, SavedStateHandle(), clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect {}
        }

        val beforeMidnight = vm.uiState.first { !it.isLoading }
        assertEquals(LocalDate.of(2027, 1, 31), beforeMidnight.currentDate)
        assertEquals(listOf("Jan End Case"), beforeMidnight.groupedCases.today.map { it.title })
        assertEquals(listOf("Feb Start Case"), beforeMidnight.groupedCases.tomorrow.map { it.title })
        assertEquals(listOf("Feb Two Case"), beforeMidnight.groupedCases.upcoming.map { it.title })

        // Cross midnight into 01 Feb 2027
        clock.advanceTo(postMidnightIst)
        vm.refreshCurrentDate()
        advanceUntilIdle()

        val afterMidnight = vm.uiState.value
        assertEquals(LocalDate.of(2027, 2, 1), afterMidnight.currentDate)
        assertEquals(listOf("Jan End Case"), afterMidnight.groupedCases.overdue.map { it.title })
        assertEquals(listOf("Feb Start Case"), afterMidnight.groupedCases.today.map { it.title })
        assertEquals(listOf("Feb Two Case"), afterMidnight.groupedCases.tomorrow.map { it.title })
        assertTrue(afterMidnight.groupedCases.upcoming.isEmpty())

        // Reminder scheduling delay across leap month-end (28 Feb 2028 22:15 -> 29 Feb 2028 19:00)
        val leapNight = ZonedDateTime.of(2028, 2, 28, 22, 15, 0, 0, istZone)
        assertEquals(
            TimeUnit.HOURS.toMillis(20) + TimeUnit.MINUTES.toMillis(45),
            ReminderScheduleCalculator.computeInitialDelayMillis(leapNight),
        )
        assertEquals(
            CaseScheduleGroup.TOMORROW,
            CaseGrouping.classify(LocalDate.of(2028, 3, 1), LocalDate.of(2028, 2, 29)),
        )

        // Worker fetches 02 Feb hearings on 01 Feb evening
        val eveningFebFirst = ZonedDateTime.of(2027, 2, 1, 19, 0, 0, 0, istZone).toInstant()
        clock.advanceTo(eveningFebFirst)
        var enabled = true
        val prefs = object : ReminderPreferences {
            override fun isDailyReminderEnabled() = enabled
            override fun setDailyReminderEnabled(value: Boolean) { enabled = value }
            override fun clearAll() { enabled = false }
        }
        var nextScheduled = 0
        val scheduler = object : ReminderScheduler {
            override fun scheduleDailyReminder() = Unit
            override fun scheduleNextDailyReminder() { nextScheduled++ }
            override fun ensureDailyReminderScheduled() = Unit
            override fun cancelDailyReminder() = Unit
        }
        var notifiedTitles: List<String> = emptyList()
        var notifiedTomorrow: LocalDate? = null
        val outcome = executeTomorrowHearingsReminder(
            reminderPreferences = prefs,
            reminderScheduler = scheduler,
            caseRepository = repo,
            clock = clock,
            clearNotification = {},
            postNotification = { cases, tomorrowDate ->
                notifiedTitles = cases.map { it.title }
                notifiedTomorrow = tomorrowDate
                true
            },
        )
        assertEquals(ReminderExecutionStatus.NOTIFIED, outcome)
        assertEquals(LocalDate.of(2027, 2, 2), notifiedTomorrow)
        assertEquals(listOf("Feb Two Case"), notifiedTitles)
        assertEquals(1, nextScheduled)
    }
}
