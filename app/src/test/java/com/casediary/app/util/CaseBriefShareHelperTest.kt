package com.casediary.app.util

import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class CaseBriefShareHelperTest {

    @Test
    fun dailyCauseListIncludesOverdueAndTodayWithOptionalFieldsAndExcludesPrivateNotes() {
        val today = LocalDate.of(2027, 1, 5)
        val overdue = LegalCase(
            id = 1L,
            title = "State vs. Kapoor",
            caseNumber = "CR/104/2026",
            court = "Patiala House Courts",
            courtRoom = "Room 12",
            clientName = "Vikram Kapoor",
            phone = "+919810012345",
            stage = "Arguments",
            isUrgent = true,
            nextDate = LocalDate.of(2027, 1, 2),
            notes = "CONFIDENTIAL CLIENT FEE DISCUSSION",
        )
        val todayCase = LegalCase(
            id = 2L,
            title = "Sharma vs. Verma",
            caseNumber = "",
            court = "District Court, Saket",
            clientName = "",
            nextDate = today,
            notes = "PRIVATE STRATEGY NOTE",
        )

        val formatted = CaseBriefShareHelper.formatDailyCauseList(
            today = today,
            overdueCases = listOf(overdue),
            todayCases = listOf(todayCase),
            locale = Locale.ENGLISH,
        )

        assertTrue(formatted.contains("Cause List (05 Jan 2027)"))
        assertTrue(formatted.contains("Overdue Matters"))
        assertTrue(formatted.contains("[URGENT] [CR/104/2026] State vs. Kapoor — Patiala House Courts (Room 12) • Arguments (02 Jan 2027)"))
        assertTrue(formatted.contains("Today's Hearings"))
        assertTrue(formatted.contains("1. Sharma vs. Verma — District Court, Saket (05 Jan 2027)"))
        assertFalse(formatted.contains("CONFIDENTIAL CLIENT FEE DISCUSSION"))
        assertFalse(formatted.contains("PRIVATE STRATEGY NOTE"))
        assertFalse(formatted.contains("+919810012345"))
    }

    @Test
    fun caseBriefFormatsActiveAndClosedCasesWithoutPhoneOrNotes() {
        val active = LegalCase(
            id = 1L,
            title = "Mehta vs. Jal Board",
            caseNumber = "WP(C)/412/2026",
            cnr = "DLHC010099112026",
            court = "High Court of Delhi",
            courtRoom = "Court 4",
            clientName = "Anita Mehta",
            phone = "+919810098100",
            stage = "Admission",
            nextDate = LocalDate.of(2027, 1, 10),
            notes = "Do not share notes",
        )

        val activeText = CaseBriefShareHelper.formatCaseBrief(active)
        assertTrue(activeText.contains("Case Brief: Mehta vs. Jal Board"))
        assertTrue(activeText.contains("CNR: DLHC010099112026"))
        assertTrue(activeText.contains("Bench / Room: Court 4"))
        assertTrue(activeText.contains("Stage: Admission"))
        assertTrue(activeText.contains("Next Date: 10 Jan 2027"))
        assertFalse(activeText.contains("+919810098100"))
        assertFalse(activeText.contains("Do not share notes"))

        val closedText = CaseBriefShareHelper.formatCaseBrief(active.copy(isClosed = true))
        assertTrue(closedText.contains("Status: Closed"))
        assertFalse(closedText.contains("Next Date:"))
    }

    @Test
    fun matterBriefIncludesPracticeAreaLabelWithCustomTerminologyAndOmitsPrivateData() {
        val corpMatter = LegalCase(
            id = 5L,
            title = "Project Orion Acquisition",
            caseNumber = "MA-2027-019",
            cnr = "SEC-9910",
            court = "Delaware Chancery",
            courtRoom = "Deal Desk B",
            clientName = "Meridian Inc.",
            phone = "+14155550100",
            stage = "Due Diligence",
            practiceSector = PracticeSector.BUSINESS_FINANCE_TECH,
            practiceArea = PracticeArea.MERGERS_ACQUISITIONS,
            nextDate = LocalDate.of(2027, 2, 18),
            notes = "CONFIDENTIAL VALUATION FLOOR",
        )
        val matterStrings = CauseListShareStrings.englishDefaults().copy(
            briefTitleTemplate = "Matter Brief: %1\$s",
            briefCourtLabel = "Forum / Regulator: %1\$s",
            briefCourtRoomLabel = "Authority / Desk: %1\$s",
            briefCaseNoLabel = "Matter / Case ID: %1\$s",
            briefCnrLabel = "Docket / Filing ID: %1\$s",
            briefDateLabel = "Next deadline date: %1\$s",
        )

        val text = CaseBriefShareHelper.formatCaseBrief(
            legalCase = corpMatter,
            strings = matterStrings,
            practiceDisplayLabel = "Mergers & Acquisitions (M&A)",
        )
        assertTrue(text.contains("Matter Brief: Project Orion Acquisition"))
        assertTrue(text.contains("Practice Area: Mergers & Acquisitions (M&A)"))
        assertTrue(text.contains("Forum / Regulator: Delaware Chancery"))
        assertTrue(text.contains("Docket / Filing ID: SEC-9910"))
        assertTrue(text.contains("Next deadline date: 18 Feb 2027"))
        assertFalse(text.contains("+14155550100"))
        assertFalse(text.contains("CONFIDENTIAL VALUATION FLOOR"))
    }
}
