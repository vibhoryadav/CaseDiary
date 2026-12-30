package com.casediary.app.ui.settings

import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.reminders.ReminderPreferences
import com.casediary.app.reminders.ReminderScheduler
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

private class FakeReminderPreferences(initialEnabled: Boolean = false) : ReminderPreferences {
    var enabled: Boolean = initialEnabled
    var clearAllCalls: Int = 0

    override fun isDailyReminderEnabled(): Boolean = enabled

    override fun setDailyReminderEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun clearAll() {
        enabled = false
        clearAllCalls++
    }
}

private class FakeReminderScheduler : ReminderScheduler {
    var scheduleCalls: Int = 0
    var scheduleNextCalls: Int = 0
    var ensureScheduledCalls: Int = 0
    var cancelCalls: Int = 0

    override fun scheduleDailyReminder() {
        scheduleCalls++
    }

    override fun scheduleNextDailyReminder() {
        scheduleNextCalls++
    }

    override fun ensureDailyReminderScheduled() {
        ensureScheduledCalls++
    }

    override fun cancelDailyReminder() {
        cancelCalls++
    }
}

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
    fun deleteAllDataClearsCasesHearingsAndReminderSchedule() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val prefs = FakeReminderPreferences(initialEnabled = true)
        val scheduler = FakeReminderScheduler()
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

        val viewModel = SettingsViewModel(
            caseRepository = repository,
            reminderPreferences = prefs,
            reminderScheduler = scheduler,
            areNotificationsAllowed = { true },
        )
        val events = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.feedbackEvents.collect { events.add(it) }
        }

        viewModel.deleteAllData()
        viewModel.deleteAllData()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeletingAll)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertFalse(prefs.enabled)
        assertEquals(1, prefs.clearAllCalls)
        assertEquals(1, scheduler.cancelCalls)
        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(listOf("All data deleted."), events)
        assertTrue(repository.observeCasesSortedByDate().first().isEmpty())
        assertTrue(repository.observeHearingsForCase(id).first().isEmpty())
    }

    @Test
    fun deleteAllFailureSurfacesErrorAndClearResetsIt() = runTest {
        val dao = FakeCaseDao().apply { failOnDelete = true }
        val repository = OfflineCaseRepository(dao, fixedClock)
        val viewModel = SettingsViewModel(
            caseRepository = repository,
            reminderPreferences = FakeReminderPreferences(),
            reminderScheduler = FakeReminderScheduler(),
            areNotificationsAllowed = { true },
        )

        viewModel.deleteAllData()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeletingAll)
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearError()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun reminderToggleAsksPermissionOnlyWhenTurnedOnAndHandlesRefusalGracefully() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val prefs = FakeReminderPreferences(initialEnabled = false)
        val scheduler = FakeReminderScheduler()
        var notificationsAllowed = false
        var permissionRequestCount = 0

        val viewModel = SettingsViewModel(
            caseRepository = repository,
            reminderPreferences = prefs,
            reminderScheduler = scheduler,
            areNotificationsAllowed = { notificationsAllowed },
        )

        // Default is OFF without asking for permission
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertEquals(0, permissionRequestCount)

        // Turning ON without permission invokes callback instead of enabling
        viewModel.onReminderToggleChanged(
            checked = true,
            onNeedRuntimePermission = { permissionRequestCount++ },
        )
        assertEquals(1, permissionRequestCount)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertEquals(0, scheduler.scheduleCalls)

        // Refusing permission keeps reminder OFF, sets refusal feedback cleanly, never crashes
        viewModel.onNotificationPermissionResult(granted = false)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertTrue(viewModel.uiState.value.permissionDeniedFeedback)
        assertFalse(prefs.enabled)
        assertEquals(1, scheduler.cancelCalls)

        // Later granting permission turns reminder ON and schedules WorkManager
        notificationsAllowed = true
        viewModel.onReminderToggleChanged(
            checked = true,
            onNeedRuntimePermission = { permissionRequestCount++ },
        )
        assertEquals(1, permissionRequestCount)
        assertTrue(viewModel.uiState.value.isDailyReminderEnabled)
        assertFalse(viewModel.uiState.value.permissionDeniedFeedback)
        assertTrue(prefs.enabled)
        assertEquals(1, scheduler.scheduleCalls)

        // Turning OFF cancels without asking permission
        viewModel.onReminderToggleChanged(
            checked = false,
            onNeedRuntimePermission = { permissionRequestCount++ },
        )
        assertEquals(1, permissionRequestCount)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertFalse(prefs.enabled)
        assertEquals(2, scheduler.cancelCalls)
    }

    @Test
    fun refreshDetectsRevokedSystemPermissionWithoutTurningOffPreferenceOrCrashing() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val prefs = FakeReminderPreferences(initialEnabled = true)
        val scheduler = FakeReminderScheduler()
        var notificationsAllowed = false

        val viewModel = SettingsViewModel(
            caseRepository = repository,
            reminderPreferences = prefs,
            reminderScheduler = scheduler,
            areNotificationsAllowed = { notificationsAllowed },
        )

        assertTrue(viewModel.uiState.value.notificationsBlockedInSystemSettings)

        notificationsAllowed = true
        viewModel.refreshReminderState()
        assertFalse(viewModel.uiState.value.notificationsBlockedInSystemSettings)
        assertEquals(1, scheduler.ensureScheduledCalls)
    }

    @Test
    fun permissionGrantedWhileSystemToggleBlockedShowsBlockedWarningInsteadOfEnabling() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val prefs = FakeReminderPreferences(initialEnabled = false)
        val scheduler = FakeReminderScheduler()

        val viewModel = SettingsViewModel(
            caseRepository = repository,
            reminderPreferences = prefs,
            reminderScheduler = scheduler,
            areNotificationsAllowed = { false },
        )

        viewModel.onNotificationPermissionResult(granted = true)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertFalse(prefs.enabled)
        assertTrue(viewModel.uiState.value.notificationsBlockedInSystemSettings)
        assertFalse(viewModel.uiState.value.permissionDeniedFeedback)
        assertEquals(1, scheduler.cancelCalls)
    }
}
