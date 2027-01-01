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
        isClosed: Boolean = false,
        closedAtEpochMillis: Long? = null,
    ) = LegalCase(
        id = id,
        title = title,
        caseNumber = caseNumber,
        court = "District Court, Saket",
        clientName = clientName,
        nextDate = nextDate,
        isClosed = isClosed,
        closedAtEpochMillis = closedAtEpochMillis,
    )

    @Test
    fun classifiesOverdueTodayTomorrowUpcomingAndClosedAcrossBoundaries() {
        assertEquals(CaseScheduleGroup.OVERDUE, CaseGrouping.classify(LocalDate.of(2026, 12, 30), today))
        assertEquals(CaseScheduleGroup.TODAY, CaseGrouping.classify(LocalDate.of(2026, 12, 31), today))
        assertEquals(CaseScheduleGroup.TOMORROW, CaseGrouping.classify(LocalDate.of(2027, 1, 1), today))
        assertEquals(CaseScheduleGroup.UPCOMING, CaseGrouping.classify(LocalDate.of(2027, 1, 2), today))
        assertEquals(CaseScheduleGroup.CLOSED, CaseGrouping.classify(LocalDate.of(2026, 12, 30), today, isClosed = true))

        val leapEve = LocalDate.of(2028, 2, 28)
        assertEquals(CaseScheduleGroup.TOMORROW, CaseGrouping.classify(LocalDate.of(2028, 2, 29), leapEve))
        assertEquals(CaseScheduleGroup.UPCOMING, CaseGrouping.classify(LocalDate.of(2028, 3, 1), leapEve))
    }

    @Test
    fun filterAndGroupRoutesClosedCasesOutOfActiveGroupsAndPreservesSearch() {
        assertTrue(CaseGrouping.filterAndGroup(emptyList(), today, "").isEmpty)

        val cases = listOf(
            sampleCase(4, "Rao vs. Gupta", "FAO/88/2026", "Kiran Rao", LocalDate.of(2027, 1, 10)),
            sampleCase(2, "Sharma vs. Verma", "CS/218/2026", "Rajesh Sharma", LocalDate.of(2026, 12, 31)),
            sampleCase(1, "State vs. Ajay", "CR/104/2026", "Ajay Kumar", LocalDate.of(2026, 12, 29)),
            sampleCase(3, "Mehta vs. Jal Board", "WP(C)/412/2026", "Anita Mehta", LocalDate.of(2027, 1, 1)),
            sampleCase(5, "Extra Today Case", "CS/219/2026", "Deepak Nair", LocalDate.of(2026, 12, 31)),
            sampleCase(6, "Old Closed Matter", "CR/12/2025", "Vikram Singh", LocalDate.of(2026, 12, 10), isClosed = true, closedAtEpochMillis = 9_000L),
        )

        val allGrouped = CaseGrouping.filterAndGroup(cases, today, "   \n  ")
        assertEquals(listOf(1L), allGrouped.overdue.map { it.id })
        assertEquals(listOf(2L, 5L), allGrouped.today.map { it.id })
        assertEquals(listOf(3L), allGrouped.tomorrow.map { it.id })
        assertEquals(listOf(4L), allGrouped.upcoming.map { it.id })
        assertEquals(listOf(6L), allGrouped.closed.map { it.id })

        val collapsedWhitespace = CaseGrouping.filterAndGroup(cases, today, "  jal   board ")
        assertEquals(listOf(3L), collapsedWhitespace.tomorrow.map { it.id })

        val closedSearch = CaseGrouping.filterAndGroup(cases, today, "Vikram")
        assertEquals(listOf(6L), closedSearch.closed.map { it.id })
        assertTrue(closedSearch.overdue.isEmpty())

        val specialChars = CaseGrouping.filterAndGroup(cases, today, "WP(C)/412")
        assertEquals(listOf(3L), specialChars.tomorrow.map { it.id })

        val noMatch = CaseGrouping.filterAndGroup(cases, today, "Saket")
        assertTrue(noMatch.isEmpty)
    }

    @Test
    fun summarizeDiaryAndFiltersSupportUrgentCourtDateAndClosedSlices() {
        val cases = listOf(
            sampleCase(1, "Overdue Urgent", "CR/1/2026", "A", today.minusDays(1))
                .copy(court = "Patiala House Courts", isUrgent = true),
            sampleCase(2, "Today Regular", "CS/2/2026", "B", today)
                .copy(court = "District Court, Saket", isUrgent = false),
            sampleCase(3, "Tomorrow Urgent", "WP/3/2026", "C", today.plusDays(1))
                .copy(court = "High Court of Delhi", isUrgent = true),
            sampleCase(4, "Closed Urgent", "FAO/4/2026", "D", today)
                .copy(court = "District Court, Saket", isUrgent = true, isClosed = true),
        )

        val summary = CaseGrouping.summarizeDiary(cases, today)
        assertEquals(1, summary.overdueCount)
        assertEquals(1, summary.todayCount)
        assertEquals(1, summary.tomorrowCount)
        assertEquals(2, summary.urgentCount)
        assertEquals(listOf("District Court, Saket", "High Court of Delhi", "Patiala House Courts"), summary.courts)
        assertEquals(1, summary.activeCountByDate[today])

        val urgentOnly = CaseGrouping.filterAndGroup(cases, today, "", filterMode = HomeFilterMode.URGENT)
        assertEquals(listOf(1L), urgentOnly.overdue.map { it.id })
        assertEquals(listOf(3L), urgentOnly.tomorrow.map { it.id })
        assertTrue(urgentOnly.today.isEmpty())
        assertTrue(urgentOnly.closed.isEmpty())

        val saketOnly = CaseGrouping.filterAndGroup(cases, today, "", selectedCourt = "District Court, Saket")
        assertEquals(listOf(2L), saketOnly.today.map { it.id })
        assertEquals(listOf(4L), saketOnly.closed.map { it.id })

        val specificDate = CaseGrouping.filterAndGroup(cases, today, "", selectedDate = today.plusDays(1))
        assertEquals(listOf(3L), specificDate.tomorrow.map { it.id })
        assertTrue(specificDate.today.isEmpty())
    }
}
