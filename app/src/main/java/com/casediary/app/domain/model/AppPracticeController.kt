package com.casediary.app.domain.model

import com.casediary.app.reminders.ReminderPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PracticeProfileSelection(
    val sector: PracticeSector? = null,
    val area: PracticeArea? = null,
) {
    val resolvedSector: PracticeSector?
        get() = area?.sector ?: sector
}

interface AppPracticeController {
    val selection: StateFlow<PracticeProfileSelection>
    fun setPracticeProfile(sector: PracticeSector?, area: PracticeArea?)
    fun refresh() = Unit
}

class PrefsAppPracticeController(
    private val preferences: ReminderPreferences,
) : AppPracticeController {

    private val _selection = MutableStateFlow(loadSelection())
    override val selection: StateFlow<PracticeProfileSelection> = _selection.asStateFlow()

    private fun loadSelection(): PracticeProfileSelection {
        val area = PracticeArea.fromStorageKey(preferences.getPracticeAreaKey())
        val sector = area?.sector ?: PracticeSector.fromStorageKey(preferences.getPracticeSectorKey())
        return PracticeProfileSelection(sector = sector, area = area)
    }

    override fun setPracticeProfile(sector: PracticeSector?, area: PracticeArea?) {
        val resolvedSector = area?.sector ?: sector
        preferences.setPracticeSectorKey(resolvedSector?.storageKey)
        preferences.setPracticeAreaKey(area?.storageKey)
        _selection.value = PracticeProfileSelection(sector = resolvedSector, area = area)
    }

    override fun refresh() {
        _selection.value = loadSelection()
    }
}
