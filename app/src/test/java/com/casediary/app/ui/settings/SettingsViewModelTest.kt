package com.casediary.app.ui.settings

import com.casediary.app.R
import com.casediary.app.data.repository.FakeCaseDao
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.domain.model.PrefsAppPracticeController
import com.casediary.app.localization.AppLanguage
import com.casediary.app.localization.AppLanguageController
import com.casediary.app.reminders.ReminderPreferences
import com.casediary.app.reminders.ReminderScheduler
import com.casediary.app.ui.theme.AppDarkModePreference
import com.casediary.app.ui.theme.AppThemePalette
import com.casediary.app.ui.theme.PrefsAppThemeController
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
    var storedLanguageTag: String? = null
    var storedPaletteKey: String? = null
    var storedDarkModeKey: String? = null
    var storedPracticeSectorKey: String? = null
    var storedPracticeAreaKey: String? = null
    var clearReminderCalls: Int = 0
    var clearAllCalls: Int = 0

    override fun isDailyReminderEnabled(): Boolean = enabled

    override fun setDailyReminderEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun getLanguageTag(): String? = storedLanguageTag

    override fun setLanguageTag(tag: String) {
        storedLanguageTag = tag
    }

    override fun getThemePaletteKey(): String? = storedPaletteKey

    override fun setThemePaletteKey(key: String) {
        storedPaletteKey = key
    }

    override fun getDarkModeKey(): String? = storedDarkModeKey

    override fun setDarkModeKey(key: String) {
        storedDarkModeKey = key
    }

    override fun getPracticeSectorKey(): String? = storedPracticeSectorKey

    override fun setPracticeSectorKey(key: String?) {
        storedPracticeSectorKey = key
    }

    override fun getPracticeAreaKey(): String? = storedPracticeAreaKey

    override fun setPracticeAreaKey(key: String?) {
        storedPracticeAreaKey = key
    }

    override fun clearReminderState() {
        enabled = false
        clearReminderCalls++
    }

    override fun clearAll() {
        enabled = false
        storedLanguageTag = null
        storedPracticeSectorKey = null
        storedPracticeAreaKey = null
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

private class FakeLanguageController(
    initial: AppLanguage = AppLanguage.ENGLISH,
) : AppLanguageController {
    var active: AppLanguage = initial
    val setCalls = mutableListOf<AppLanguage>()

    override fun currentLanguage(): AppLanguage = active

    override fun setLanguage(language: AppLanguage) {
        active = language
        setCalls.add(language)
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
    fun deleteAllDataClearsCasesHearingsAndReminderScheduleWhilePreservingLanguage() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val prefs = FakeReminderPreferences(initialEnabled = true).apply {
            setLanguageTag("hi")
        }
        val scheduler = FakeReminderScheduler()
        val languageController = FakeLanguageController(AppLanguage.HINDI)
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
            languageController = languageController,
            areNotificationsAllowed = { true },
        )
        val events = mutableListOf<Int>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.feedbackEvents.collect { events.add(it) }
        }

        viewModel.deleteAllData()
        viewModel.deleteAllData()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeletingAll)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertFalse(prefs.enabled)
        assertEquals("hi", prefs.storedLanguageTag)
        assertEquals(AppLanguage.HINDI, viewModel.uiState.value.currentLanguage)
        assertEquals(1, prefs.clearReminderCalls)
        assertEquals(1, scheduler.cancelCalls)
        assertNull(viewModel.uiState.value.errorMessageRes)
        assertEquals(listOf(R.string.feedback_all_data_deleted), events)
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
            languageController = FakeLanguageController(),
            areNotificationsAllowed = { true },
        )

        viewModel.deleteAllData()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeletingAll)
        assertNotNull(viewModel.uiState.value.errorMessageRes)

        viewModel.clearError()
        assertNull(viewModel.uiState.value.errorMessageRes)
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
            languageController = FakeLanguageController(),
            areNotificationsAllowed = { notificationsAllowed },
        )

        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertEquals(0, permissionRequestCount)

        viewModel.onReminderToggleChanged(
            checked = true,
            onNeedRuntimePermission = { permissionRequestCount++ },
        )
        assertEquals(1, permissionRequestCount)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertEquals(0, scheduler.scheduleCalls)

        viewModel.onNotificationPermissionResult(granted = false)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertTrue(viewModel.uiState.value.permissionDeniedFeedback)
        assertFalse(prefs.enabled)
        assertEquals(1, scheduler.cancelCalls)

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
            languageController = FakeLanguageController(),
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
            languageController = FakeLanguageController(),
            areNotificationsAllowed = { false },
        )

        viewModel.onNotificationPermissionResult(granted = true)
        assertFalse(viewModel.uiState.value.isDailyReminderEnabled)
        assertFalse(prefs.enabled)
        assertTrue(viewModel.uiState.value.notificationsBlockedInSystemSettings)
        assertFalse(viewModel.uiState.value.permissionDeniedFeedback)
        assertEquals(1, scheduler.cancelCalls)
    }

    @Test
    fun selectingLanguageUpdatesStateAndDelegatesOncePerChange() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val controller = FakeLanguageController(AppLanguage.ENGLISH)
        val viewModel = SettingsViewModel(
            caseRepository = repository,
            reminderPreferences = FakeReminderPreferences(),
            reminderScheduler = FakeReminderScheduler(),
            languageController = controller,
            areNotificationsAllowed = { true },
        )

        // Repeating current selection is a no-op
        viewModel.onLanguageSelected(AppLanguage.ENGLISH)
        assertTrue(controller.setCalls.isEmpty())

        viewModel.onLanguageSelected(AppLanguage.HINDI)
        assertEquals(AppLanguage.HINDI, viewModel.uiState.value.currentLanguage)
        assertEquals(listOf(AppLanguage.HINDI), controller.setCalls)

        // Deleting all data preserves selected language
        viewModel.deleteAllData()
        advanceUntilIdle()
        assertEquals(AppLanguage.HINDI, viewModel.uiState.value.currentLanguage)
    }

    @Test
    fun selectingThemePaletteAndDarkModeUpdatesControllerAndPersistsAcrossDeleteAll() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val prefs = FakeReminderPreferences()
        val themeController = PrefsAppThemeController(prefs)
        val viewModel = SettingsViewModel(
            caseRepository = repository,
            reminderPreferences = prefs,
            reminderScheduler = FakeReminderScheduler(),
            languageController = FakeLanguageController(),
            areNotificationsAllowed = { true },
            themeController = themeController,
        )

        assertEquals(AppThemePalette.HERITAGE_CHAMBERS, viewModel.uiState.value.selectedPalette)
        assertEquals(AppDarkModePreference.SYSTEM, viewModel.uiState.value.darkModePreference)

        viewModel.onThemePaletteSelected(AppThemePalette.MODERN_CORPORATE)
        viewModel.onDarkModeSelected(AppDarkModePreference.DARK)

        assertEquals(AppThemePalette.MODERN_CORPORATE, viewModel.uiState.value.selectedPalette)
        assertEquals(AppDarkModePreference.DARK, viewModel.uiState.value.darkModePreference)
        assertEquals(AppThemePalette.MODERN_CORPORATE, themeController.selection.value.palette)
        assertEquals(AppDarkModePreference.DARK, themeController.selection.value.darkMode)

        viewModel.deleteAllData()
        advanceUntilIdle()
        assertEquals(AppThemePalette.MODERN_CORPORATE, themeController.selection.value.palette)
        assertEquals(AppDarkModePreference.DARK, themeController.selection.value.darkMode)
    }

    @Test
    fun selectingPracticeProfilePersistsAcrossControllerAndDeleteAll() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), fixedClock)
        val prefs = FakeReminderPreferences()
        val practiceController = PrefsAppPracticeController(prefs)
        val viewModel = SettingsViewModel(
            caseRepository = repository,
            reminderPreferences = prefs,
            reminderScheduler = FakeReminderScheduler(),
            languageController = FakeLanguageController(),
            areNotificationsAllowed = { true },
            practiceController = practiceController,
        )

        assertNull(viewModel.uiState.value.practiceProfile.resolvedSector)
        assertNull(viewModel.uiState.value.practiceProfile.area)

        viewModel.onPracticeProfileSelected(
            sector = PracticeSector.BUSINESS_FINANCE_TECH,
            area = PracticeArea.INTELLECTUAL_PROPERTY,
        )
        assertEquals(PracticeSector.BUSINESS_FINANCE_TECH, prefs.getPracticeSectorKey()?.let(PracticeSector::fromStorageKey))
        assertEquals(PracticeArea.INTELLECTUAL_PROPERTY, practiceController.selection.value.area)

        viewModel.deleteAllData()
        advanceUntilIdle()
        assertEquals(PracticeArea.INTELLECTUAL_PROPERTY, viewModel.uiState.value.practiceProfile.area)
    }
}
