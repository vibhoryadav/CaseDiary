package com.casediary.app.domain.model

import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import java.time.LocalDate

enum class CaseScheduleGroup {
    OVERDUE,
    TODAY,
    TOMORROW,
    UPCOMING,
    CLOSED,
}

enum class HomeFilterMode {
    ALL,
    URGENT,
    OVERDUE,
    TODAY,
    TOMORROW,
    CLOSED,
}

data class HomeDiarySummary(
    val overdueCount: Int = 0,
    val todayCount: Int = 0,
    val tomorrowCount: Int = 0,
    val urgentCount: Int = 0,
    val courts: List<String> = emptyList(),
    val activeSectors: List<PracticeSector> = emptyList(),
    val activeCountByDate: Map<LocalDate, Int> = emptyMap(),
)

data class GroupedCases(
    val overdue: List<LegalCase> = emptyList(),
    val today: List<LegalCase> = emptyList(),
    val tomorrow: List<LegalCase> = emptyList(),
    val upcoming: List<LegalCase> = emptyList(),
    val closed: List<LegalCase> = emptyList(),
) {
    val isEmpty: Boolean
        get() = overdue.isEmpty() &&
            today.isEmpty() &&
            tomorrow.isEmpty() &&
            upcoming.isEmpty() &&
            closed.isEmpty()
}

object CaseGrouping {
    private val whitespaceRegex = Regex("\\s+")

    fun classify(
        nextDate: LocalDate,
        today: LocalDate,
        isClosed: Boolean = false,
    ): CaseScheduleGroup {
        if (isClosed) return CaseScheduleGroup.CLOSED
        val tomorrow = today.plusDays(1)
        return when {
            nextDate.isBefore(today) -> CaseScheduleGroup.OVERDUE
            nextDate.isEqual(today) -> CaseScheduleGroup.TODAY
            nextDate.isEqual(tomorrow) -> CaseScheduleGroup.TOMORROW
            else -> CaseScheduleGroup.UPCOMING
        }
    }

    fun normalizeQuery(query: String): String {
        return InputSanitizer
            .sanitizeSingleLine(query, InputLimits.SEARCH_QUERY_MAX)
            .replace(whitespaceRegex, " ")
    }

    fun summarizeDiary(
        cases: List<LegalCase>,
        today: LocalDate,
    ): HomeDiarySummary {
        var overdue = 0
        var todayCount = 0
        var tomorrow = 0
        var urgent = 0
        val courtSet = linkedSetOf<String>()
        val sectorSet = linkedSetOf<PracticeSector>()
        val dateCounts = linkedMapOf<LocalDate, Int>()

        cases.forEach { item ->
            val cleanCourt = item.court.trim()
            if (cleanCourt.isNotEmpty()) {
                courtSet.add(cleanCourt)
            }
            item.resolvedSector?.let { sectorSet.add(it) }
            if (!item.isClosed) {
                if (item.isUrgent) urgent++
                dateCounts[item.nextDate] = (dateCounts[item.nextDate] ?: 0) + 1
                when (classify(item.nextDate, today, isClosed = false)) {
                    CaseScheduleGroup.OVERDUE -> overdue++
                    CaseScheduleGroup.TODAY -> todayCount++
                    CaseScheduleGroup.TOMORROW -> tomorrow++
                    CaseScheduleGroup.UPCOMING, CaseScheduleGroup.CLOSED -> Unit
                }
            }
        }
        return HomeDiarySummary(
            overdueCount = overdue,
            todayCount = todayCount,
            tomorrowCount = tomorrow,
            urgentCount = urgent,
            courts = courtSet.sorted(),
            activeSectors = PracticeSector.entries.filter { it in sectorSet },
            activeCountByDate = dateCounts,
        )
    }

    fun filterAndGroup(
        cases: List<LegalCase>,
        today: LocalDate,
        query: String,
        filterMode: HomeFilterMode = HomeFilterMode.ALL,
        selectedCourt: String? = null,
        selectedDate: LocalDate? = null,
        selectedSector: PracticeSector? = null,
        selectedArea: PracticeArea? = null,
    ): GroupedCases {
        val normalizedQuery = normalizeQuery(query)
        val filtered = cases.filter { legalCase ->
            val matchesQuery = normalizedQuery.isEmpty() ||
                legalCase.title.contains(normalizedQuery, ignoreCase = true) ||
                legalCase.clientName.contains(normalizedQuery, ignoreCase = true) ||
                legalCase.caseNumber.contains(normalizedQuery, ignoreCase = true)

            val matchesCourt = selectedCourt.isNullOrBlank() ||
                legalCase.court.equals(selectedCourt, ignoreCase = true)

            val matchesDate = selectedDate == null ||
                (!legalCase.isClosed && legalCase.nextDate.isEqual(selectedDate))

            val matchesSector = selectedSector == null ||
                legalCase.resolvedSector == selectedSector

            val matchesArea = selectedArea == null ||
                legalCase.practiceArea == selectedArea

            val group = classify(legalCase.nextDate, today, legalCase.isClosed)
            val matchesMode = when (filterMode) {
                HomeFilterMode.ALL -> true
                HomeFilterMode.URGENT -> !legalCase.isClosed && legalCase.isUrgent
                HomeFilterMode.OVERDUE -> group == CaseScheduleGroup.OVERDUE
                HomeFilterMode.TODAY -> group == CaseScheduleGroup.TODAY
                HomeFilterMode.TOMORROW -> group == CaseScheduleGroup.TOMORROW
                HomeFilterMode.CLOSED -> group == CaseScheduleGroup.CLOSED
            }

            matchesQuery && matchesCourt && matchesDate && matchesSector && matchesArea && matchesMode
        }

        val sortedActive = filtered
            .filterNot { it.isClosed }
            .sortedWith(
                compareBy<LegalCase> { it.nextDate }
                    .thenByDescending { it.isUrgent }
                    .thenBy { it.id },
            )

        val sortedClosed = filtered
            .filter { it.isClosed }
            .sortedWith(
                compareByDescending<LegalCase> { it.closedAtEpochMillis ?: it.updatedAtEpochMillis }
                    .thenByDescending { it.id },
            )

        val overdue = mutableListOf<LegalCase>()
        val todayCases = mutableListOf<LegalCase>()
        val tomorrowCases = mutableListOf<LegalCase>()
        val upcoming = mutableListOf<LegalCase>()

        sortedActive.forEach { legalCase ->
            when (classify(legalCase.nextDate, today, isClosed = false)) {
                CaseScheduleGroup.OVERDUE -> overdue.add(legalCase)
                CaseScheduleGroup.TODAY -> todayCases.add(legalCase)
                CaseScheduleGroup.TOMORROW -> tomorrowCases.add(legalCase)
                CaseScheduleGroup.UPCOMING -> upcoming.add(legalCase)
                CaseScheduleGroup.CLOSED -> Unit
            }
        }

        return GroupedCases(
            overdue = overdue,
            today = todayCases,
            tomorrow = tomorrowCases,
            upcoming = upcoming,
            closed = sortedClosed,
        )
    }
}
