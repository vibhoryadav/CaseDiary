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

        val sortedActive = filtered
            .filterNot { it.isClosed }
            .sortedWith(compareBy<LegalCase> { it.nextDate }.thenBy { it.id })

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
