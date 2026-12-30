package com.casediary.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CaseGroupingTest {

    private val today = LocalDate.of(2026, 12, 31)

    private fun sampleCase(
        id: Long,
        title: String,
        caseNumber: String,
        clientName: String,
        nextDate: LocalDate,
    ) = LegalCase(
        id = id,
        title = title,
        caseNumber = caseNumber,
        court = "District Court, Saket",
        clientName = clientName,
        nextDate = nextDate,
    )

    @Test
    fun classifiesOverdueTodayTomorrowAndUpcomingAcrossYearAndLeapBoundaries() {
        assertEquals(CaseScheduleGroup.OVERDUE, CaseGrouping.classify(LocalDate.of(2026, 12, 30), today))
        assertEquals(CaseScheduleGroup.TODAY, CaseGrouping.classify(LocalDate.of(2026, 12, 31), today))
        assertEquals(CaseScheduleGroup.TOMORROW, CaseGrouping.classify(LocalDate.of(2027, 1, 1), today))
        assertEquals(CaseScheduleGroup.UPCOMING, CaseGrouping.classify(LocalDate.of(2027, 1, 2), today))

        val leapEve = LocalDate.of(2028, 2, 28)
        assertEquals(CaseScheduleGroup.TOMORROW, CaseGrouping.classify(LocalDate.of(2028, 2, 29), leapEve))
        assertEquals(CaseScheduleGroup.UPCOMING, CaseGrouping.classify(LocalDate.of(2028, 3, 1), leapEve))
    }

    @Test
    fun filterAndGroupHandlesEmptyWhitespaceSpecialCharsAndPreservesOrder() {
        assertTrue(CaseGrouping.filterAndGroup(emptyList(), today, "").isEmpty)

        val cases = listOf(
            sampleCase(4, "Rao vs. Gupta", "FAO/88/2026", "Kiran Rao", LocalDate.of(2027, 1, 10)),
            sampleCase(2, "Sharma vs. Verma", "CS/218/2026", "Rajesh Sharma", LocalDate.of(2026, 12, 31)),
            sampleCase(1, "State vs. Ajay", "CR/104/2026", "Ajay Kumar", LocalDate.of(2026, 12, 29)),
            sampleCase(3, "Mehta vs. Jal Board", "WP(C)/412/2026", "Anita Mehta", LocalDate.of(2027, 1, 1)),
            sampleCase(5, "Extra Today Case", "CS/219/2026", "Deepak Nair", LocalDate.of(2026, 12, 31)),
        )

        val allGrouped = CaseGrouping.filterAndGroup(cases, today, "   \n  ")
        assertEquals(listOf(1L), allGrouped.overdue.map { it.id })
        assertEquals(listOf(2L, 5L), allGrouped.today.map { it.id })
        assertEquals(listOf(3L), allGrouped.tomorrow.map { it.id })
        assertEquals(listOf(4L), allGrouped.upcoming.map { it.id })

        val collapsedWhitespace = CaseGrouping.filterAndGroup(cases, today, "  jal   board ")
        assertEquals(listOf(3L), collapsedWhitespace.tomorrow.map { it.id })

        val specialChars = CaseGrouping.filterAndGroup(cases, today, "WP(C)/412")
        assertEquals(listOf(3L), specialChars.tomorrow.map { it.id })

        val byClient = CaseGrouping.filterAndGroup(cases, today, "rajesh")
        assertEquals(listOf(2L), byClient.today.map { it.id })

        val noMatch = CaseGrouping.filterAndGroup(cases, today, "Saket")
        assertTrue(noMatch.isEmpty)
    }
}
