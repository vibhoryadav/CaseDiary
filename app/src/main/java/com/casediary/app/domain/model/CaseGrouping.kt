package com.casediary.app.domain.model

import java.time.LocalDate

enum class CaseScheduleGroup {
    OVERDUE,
    TODAY,
    TOMORROW,
    UPCOMING,
}

data class GroupedCases(
    val overdue: List<LegalCase> = emptyList(),
    val today: List<LegalCase> = emptyList(),
    val tomorrow: List<LegalCase> = emptyList(),
    val upcoming: List<LegalCase> = emptyList(),
) {
    val isEmpty: Boolean
        get() = overdue.isEmpty() && today.isEmpty() && tomorrow.isEmpty() && upcoming.isEmpty()
}

object CaseGrouping {
    private val whitespaceRegex = Regex("\\s+")

    fun classify(nextDate: LocalDate, today: LocalDate): CaseScheduleGroup {
        val tomorrow = today.plusDays(1)
        return when {
            nextDate.isBefore(today) -> CaseScheduleGroup.OVERDUE
            nextDate.isEqual(today) -> CaseScheduleGroup.TODAY
            nextDate.isEqual(tomorrow) -> CaseScheduleGroup.TOMORROW
            else -> CaseScheduleGroup.UPCOMING
        }
    }

    fun normalizeQuery(query: String): String {
        return query.trim().replace(whitespaceRegex, " ")
    }

    fun filterAndGroup(
        cases: List<LegalCase>,
        today: LocalDate,
        query: String,
    ): GroupedCases {
        val normalizedQuery = normalizeQuery(query)
        val filtered = if (normalizedQuery.isEmpty()) {
            cases
        } else {
            cases.filter { legalCase ->
                legalCase.title.contains(normalizedQuery, ignoreCase = true) ||
                    legalCase.clientName.contains(normalizedQuery, ignoreCase = true) ||
                    legalCase.caseNumber.contains(normalizedQuery, ignoreCase = true)
            }
        }

        val sorted = filtered.sortedWith(
            compareBy<LegalCase> { it.nextDate }.thenBy { it.id },
        )

        val overdue = mutableListOf<LegalCase>()
        val todayCases = mutableListOf<LegalCase>()
        val tomorrowCases = mutableListOf<LegalCase>()
        val upcoming = mutableListOf<LegalCase>()

        sorted.forEach { legalCase ->
            when (classify(legalCase.nextDate, today)) {
                CaseScheduleGroup.OVERDUE -> overdue.add(legalCase)
                CaseScheduleGroup.TODAY -> todayCases.add(legalCase)
                CaseScheduleGroup.TOMORROW -> tomorrowCases.add(legalCase)
                CaseScheduleGroup.UPCOMING -> upcoming.add(legalCase)
            }
        }

        return GroupedCases(
            overdue = overdue,
            today = todayCases,
            tomorrow = tomorrowCases,
            upcoming = upcoming,
        )
    }
}
