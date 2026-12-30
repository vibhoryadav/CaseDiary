package com.casediary.app.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.casediary.app.CaseDiaryApplication
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.localization.LocaleContextHelper
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.LocalDate

internal enum class ReminderExecutionStatus {
    DISABLED_SKIPPED,
    EMPTY_SKIPPED,
    NOTIFIED,
    PERMISSION_UNAVAILABLE,
}

internal suspend fun executeTomorrowHearingsReminder(
    reminderPreferences: ReminderPreferences,
    reminderScheduler: ReminderScheduler,
    caseRepository: CaseRepository,
    clock: Clock,
    clearNotification: () -> Unit,
    postNotification: (List<LegalCase>, LocalDate) -> Boolean,
): ReminderExecutionStatus {
    if (!reminderPreferences.isDailyReminderEnabled()) {
        clearNotification()
        return ReminderExecutionStatus.DISABLED_SKIPPED
    }

    val tomorrow = LocalDate.now(clock).plusDays(1)
    val tomorrowCases = caseRepository.getActiveCasesForDate(tomorrow)
    val outcome = if (tomorrowCases.isEmpty()) {
        clearNotification()
        ReminderExecutionStatus.EMPTY_SKIPPED
    } else if (postNotification(tomorrowCases, tomorrow)) {
        ReminderExecutionStatus.NOTIFIED
    } else {
        ReminderExecutionStatus.PERMISSION_UNAVAILABLE
    }

    // Re-check enabled flag and only schedule tomorrow's work on normal completion so retries stay intact.
    if (reminderPreferences.isDailyReminderEnabled()) {
        reminderScheduler.scheduleNextDailyReminder()
    }

    return outcome
}

class TomorrowHearingsWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? CaseDiaryApplication ?: return Result.success()
        val container = app.appContainer

        return try {
            val localizedContext = LocaleContextHelper.localizedContext(
                context = applicationContext,
                reminderPreferences = container.reminderPreferences,
            )
            executeTomorrowHearingsReminder(
                reminderPreferences = container.reminderPreferences,
                reminderScheduler = container.reminderScheduler,
                caseRepository = container.caseRepository,
                clock = container.clock,
                clearNotification = { ReminderNotifier.cancelNotification(applicationContext) },
                postNotification = { tomorrowCases, tomorrowDate ->
                    ReminderNotifier.showTomorrowHearingsNotification(
                        context = localizedContext,
                        tomorrowCases = tomorrowCases,
                        tomorrowDate = tomorrowDate,
                    )
                },
            )
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
