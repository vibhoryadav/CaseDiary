package com.casediary.app.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.casediary.app.localization.LocaleContextHelper
import java.time.Clock
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

interface ReminderScheduler {
    fun scheduleDailyReminder()
    fun scheduleNextDailyReminder()
    fun ensureDailyReminderScheduled()
    fun cancelDailyReminder()
}

object ReminderScheduleCalculator {
    val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(19, 0)

    /**
     * Returns milliseconds until the next local occurrence of [reminderTime].
     * Always stays positive even when invoked at or just past [reminderTime].
     */
    fun computeInitialDelayMillis(
        now: ZonedDateTime,
        reminderTime: LocalTime = DEFAULT_REMINDER_TIME,
    ): Long {
        val todayTarget = now.toLocalDate().atTime(reminderTime).atZone(now.zone)
        val nextTarget = if (todayTarget.isAfter(now)) {
            todayTarget
        } else {
            now.toLocalDate().plusDays(1).atTime(reminderTime).atZone(now.zone)
        }
        return maxOf(1_000L, Duration.between(now, nextTarget).toMillis())
    }

    /**
     * Returns milliseconds until tomorrow's [reminderTime], preventing same-day
     * double triggers if WorkManager executes slightly early around 19:00.
     */
    fun computeNextDayReminderDelayMillis(
        now: ZonedDateTime,
        reminderTime: LocalTime = DEFAULT_REMINDER_TIME,
    ): Long {
        val tomorrowTarget = now.toLocalDate().plusDays(1).atTime(reminderTime).atZone(now.zone)
        return maxOf(1_000L, Duration.between(now, tomorrowTarget).toMillis())
    }
}

class WorkManagerReminderScheduler(
    context: Context,
    private val clock: Clock,
    private val reminderPreferences: ReminderPreferences = SharedPreferencesReminderPreferences(context),
) : ReminderScheduler {

    private val appContext = context.applicationContext

    private fun ensureLocalizedChannel() {
        ReminderNotifier.ensureChannel(LocaleContextHelper.localizedContext(appContext, reminderPreferences))
    }

    override fun scheduleDailyReminder() {
        ensureLocalizedChannel()
        enqueue(
            policy = ExistingWorkPolicy.REPLACE,
            initialDelayMillis = ReminderScheduleCalculator.computeInitialDelayMillis(
                now = ZonedDateTime.now(clock),
            ),
        )
    }

    override fun scheduleNextDailyReminder() {
        ensureLocalizedChannel()
        enqueue(
            policy = ExistingWorkPolicy.APPEND_OR_REPLACE,
            initialDelayMillis = ReminderScheduleCalculator.computeNextDayReminderDelayMillis(
                now = ZonedDateTime.now(clock),
            ),
        )
    }

    override fun ensureDailyReminderScheduled() {
        ensureLocalizedChannel()
        enqueue(
            policy = ExistingWorkPolicy.KEEP,
            initialDelayMillis = ReminderScheduleCalculator.computeInitialDelayMillis(
                now = ZonedDateTime.now(clock),
            ),
        )
    }

    override fun cancelDailyReminder() {
        WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        ReminderNotifier.cancelNotification(appContext)
    }

    private fun enqueue(policy: ExistingWorkPolicy, initialDelayMillis: Long) {
        val request = OneTimeWorkRequestBuilder<TomorrowHearingsWorker>()
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(appContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            policy,
            request,
        )
    }

    companion object {
        const val UNIQUE_WORK_NAME = "daily_tomorrow_hearings_reminder"
    }
}
