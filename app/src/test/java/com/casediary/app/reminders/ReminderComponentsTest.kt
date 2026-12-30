package com.casediary.app.reminders

import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private class RecordingScheduler : ReminderScheduler {
    var nextDayCalls: Int = 0
    override fun scheduleDailyReminder() = Unit
    override fun scheduleNextDailyReminder() {
        nextDayCalls++
    }
    override fun ensureDailyReminderScheduled() = Unit
    override fun cancelDailyReminder() = Unit
}

class ReminderComponentsTest {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")

    @Test
    fun computeInitialDelayTargetsSameDayEveningBefore1900AndNextDayAfter1900() {
        val morning = ZonedDateTime.of(2026, 12, 30, 10, 0, 0, 0, istZone)
        assertEquals(
            TimeUnit.HOURS.toMillis(9),
            ReminderScheduleCalculator.computeInitialDelayMillis(morning),
        )

        val exactReminderTime = ZonedDateTime.of(2026, 12, 30, 19, 0, 0, 0, istZone)
        assertEquals(
            TimeUnit.HOURS.toMillis(24),
            ReminderScheduleCalculator.computeInitialDelayMillis(exactReminderTime),
        )

        // Across midnight and month-end boundary (31 Dec 22:30 -> 01 Jan 19:00 = 20h 30m)
        val monthEndNight = ZonedDateTime.of(2026, 12, 31, 22, 30, 0, 0, istZone)
        assertEquals(
            TimeUnit.HOURS.toMillis(20) + TimeUnit.MINUTES.toMillis(30),
            ReminderScheduleCalculator.computeInitialDelayMillis(monthEndNight),
        )

        // Next-day calculation after worker execution prevents same-day double-fire even if WorkManager wakes early
        val slightlyEarlyWakeup = ZonedDateTime.of(2026, 12, 30, 18, 50, 0, 0, istZone)
        assertEquals(
            TimeUnit.HOURS.toMillis(24) + TimeUnit.MINUTES.toMillis(10),
            ReminderScheduleCalculator.computeNextDayReminderDelayMillis(slightlyEarlyWakeup),
        )
    }

    @Test
    fun summaryFormatterReturnsNullWhenEmptyAndHidesClientDetailsInPublicLockscreenText() {
        val tomorrow = LocalDate.of(2026, 12, 31)
        assertNull(ReminderSummaryFormatter.format(emptyList(), tomorrow))

        val cases = (1..7).map { idx ->
            LegalCase(
                id = idx.toLong(),
                title = "Case Title $idx",
                caseNumber = "CS/$idx/2026",
                court = "Court $idx",
                clientName = "Confidential Client $idx",
                phone = "+91981001234$idx",
                nextDate = tomorrow,
                notes = "Private strategy note $idx",
            )
        }

        val summary = ReminderSummaryFormatter.format(cases, tomorrow)
        assertNotNull(summary)
        summary!!

        assertEquals("7 hearings tomorrow (31 Dec 2026)", summary.title)
        assertEquals("Case Title 1 and 6 more listed", summary.contentText)
        assertEquals(5, summary.expandedLines.size)
        assertEquals(2, summary.overflowCount)

        val combinedText = buildString {
            appendLine(summary.title)
            appendLine(summary.contentText)
            summary.expandedLines.forEach(::appendLine)
            appendLine(summary.publicTitle)
            appendLine(summary.publicText)
        }
        assertFalse(combinedText.contains("+91981001234"))
        assertFalse(combinedText.contains("Private strategy note"))
        assertFalse(summary.publicText.contains("Confidential Client"))
        assertFalse(summary.publicText.contains("Case Title 1"))
        assertTrue(summary.publicText.contains("7 hearings on 31 Dec 2026"))
    }

    @Test
    fun executeTomorrowReminderCoversDisabledEmptyNotifiedPermissionUnavailableAndReschedules() = runTest {
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T13:30:00Z"), ZoneOffset.UTC)
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val tomorrow = LocalDate.of(2026, 12, 31)

        var enabled = false
        val prefs = object : ReminderPreferences {
            override fun isDailyReminderEnabled() = enabled
            override fun setDailyReminderEnabled(value: Boolean) { enabled = value }
            override fun clearAll() { enabled = false }
        }
        val scheduler = RecordingScheduler()
        var clearedCount = 0

        // Disabled -> skips without rescheduling
        assertEquals(
            ReminderExecutionStatus.DISABLED_SKIPPED,
            executeTomorrowHearingsReminder(
                reminderPreferences = prefs,
                reminderScheduler = scheduler,
                caseRepository = repository,
                clock = fixedClock,
                clearNotification = { clearedCount++ },
                postNotification = { _, _ -> true },
            ),
        )
        assertEquals(1, clearedCount)
        assertEquals(0, scheduler.nextDayCalls)

        // Enabled + empty tomorrow -> clears notification & schedules next day
        enabled = true
        assertEquals(
            ReminderExecutionStatus.EMPTY_SKIPPED,
            executeTomorrowHearingsReminder(
                reminderPreferences = prefs,
                reminderScheduler = scheduler,
                caseRepository = repository,
                clock = fixedClock,
                clearNotification = { clearedCount++ },
                postNotification = { _, _ -> true },
            ),
        )
        assertEquals(2, clearedCount)
        assertEquals(1, scheduler.nextDayCalls)

        // Add one active and one closed case for tomorrow
        repository.saveCase(
            LegalCase(
                title = "Tomorrow Active",
                caseNumber = "CS/1/2026",
                court = "Saket",
                clientName = "Client One",
                nextDate = tomorrow,
            ),
        )
        val closedId = repository.saveCase(
            LegalCase(
                title = "Tomorrow Closed",
                caseNumber = "CS/2/2026",
                court = "Saket",
                clientName = "Client Two",
                nextDate = tomorrow,
            ),
        )
        repository.closeCase(closedId, "Settled")

        // Enabled + permission denied -> returns PERMISSION_UNAVAILABLE & keeps next day scheduled
        assertEquals(
            ReminderExecutionStatus.PERMISSION_UNAVAILABLE,
            executeTomorrowHearingsReminder(
                reminderPreferences = prefs,
                reminderScheduler = scheduler,
                caseRepository = repository,
                clock = fixedClock,
                clearNotification = { clearedCount++ },
                postNotification = { _, _ -> false },
            ),
        )
        assertEquals(2, scheduler.nextDayCalls)

        // Enabled + permission granted -> returns NOTIFIED with only active tomorrow cases
        var notifiedCases: List<LegalCase> = emptyList()
        assertEquals(
            ReminderExecutionStatus.NOTIFIED,
            executeTomorrowHearingsReminder(
                reminderPreferences = prefs,
                reminderScheduler = scheduler,
                caseRepository = repository,
                clock = fixedClock,
                clearNotification = { clearedCount++ },
                postNotification = { cases, date ->
                    assertEquals(tomorrow, date)
                    notifiedCases = cases
                    true
                },
            ),
        )
        assertEquals(listOf("Tomorrow Active"), notifiedCases.map { it.title })
        assertEquals(3, scheduler.nextDayCalls)
    }

    @Test
    fun executeTomorrowReminderDoesNotRescheduleWhenRepositoryThrows() = runTest {
        val fixedClock = Clock.fixed(Instant.parse("2026-12-30T13:30:00Z"), ZoneOffset.UTC)
        val dao = FakeCaseDao().apply { failOnRead = true }
        val repository = OfflineCaseRepository(dao, fixedClock)
        val prefs = object : ReminderPreferences {
            override fun isDailyReminderEnabled() = true
            override fun setDailyReminderEnabled(value: Boolean) = Unit
            override fun clearAll() = Unit
        }
        val scheduler = RecordingScheduler()

        val result = runCatching {
            executeTomorrowHearingsReminder(
                reminderPreferences = prefs,
                reminderScheduler = scheduler,
                caseRepository = repository,
                clock = fixedClock,
                clearNotification = {},
                postNotification = { _, _ -> true },
            )
        }
        assertTrue(result.isFailure)
        assertEquals(0, scheduler.nextDayCalls)
    }
}
