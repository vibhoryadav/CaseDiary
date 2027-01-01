package com.casediary.app.domain.model

import com.casediary.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PracticeCatalogTest {

    @Test
    fun taxonomyCoversAllFourSectorsAndThirtyTwoLawyerTypesUniquely() {
        assertEquals(4, PracticeSector.entries.size)
        assertEquals(32, PracticeArea.entries.size)

        assertEquals(10, PracticeArea.areasForSector(PracticeSector.BUSINESS_FINANCE_TECH).size)
        assertEquals(7, PracticeArea.areasForSector(PracticeSector.LITIGATION_DISPUTES).size)
        assertEquals(6, PracticeArea.areasForSector(PracticeSector.PERSONAL_FAMILY_PROPERTY).size)
        assertEquals(9, PracticeArea.areasForSector(PracticeSector.GOVERNMENT_PUBLIC_REGULATORY).size)

        assertEquals(32, PracticeArea.entries.map { it.storageKey }.distinct().size)
        assertEquals(32, PracticeArea.entries.map { it.titleRes }.distinct().size)
        assertEquals(32, PracticeArea.entries.map { it.descriptionRes }.distinct().size)
    }

    @Test
    fun everySectorAndPracticeAreaProducesAdaptiveStagesSnippetsAndStarterChecklists() {
        assertEquals(
            PracticeTerminologyMode.DEFAULT_GENERAL,
            PracticeCatalog.terminologyModeFor(sector = null, area = null),
        )
        assertTrue(PracticeCatalog.stageResIdsFor(null, null).isNotEmpty())
        assertTrue(PracticeCatalog.outcomeSnippetResIdsFor(null, null).isNotEmpty())
        assertEquals(4, PracticeCatalog.checklistTemplateResIdsFor(null, null).size)

        PracticeSector.entries.forEach { sector ->
            assertTrue(PracticeCatalog.stageResIdsFor(sector, null).isNotEmpty())
            assertTrue(PracticeCatalog.outcomeSnippetResIdsFor(sector, null).isNotEmpty())
            assertEquals(4, PracticeCatalog.checklistTemplateResIdsFor(sector, null).size)
        }

        PracticeArea.entries.forEach { area ->
            assertEquals(area, PracticeArea.fromStorageKey(area.storageKey))
            assertEquals(
                when (area.sector) {
                    PracticeSector.BUSINESS_FINANCE_TECH -> PracticeTerminologyMode.BUSINESS_CORPORATE
                    PracticeSector.LITIGATION_DISPUTES -> PracticeTerminologyMode.LITIGATION_ADR
                    PracticeSector.PERSONAL_FAMILY_PROPERTY -> PracticeTerminologyMode.PERSONAL_PROPERTY
                    PracticeSector.GOVERNMENT_PUBLIC_REGULATORY -> PracticeTerminologyMode.GOVERNMENT_REGULATORY
                },
                PracticeCatalog.terminologyModeFor(area.sector, area),
            )
            assertTrue(PracticeCatalog.stageResIdsFor(area.sector, area).size >= 4)
            assertEquals(4, PracticeCatalog.outcomeSnippetResIdsFor(area.sector, area).size)
            assertEquals(4, PracticeCatalog.checklistTemplateResIdsFor(area.sector, area).size)
        }

        assertEquals(
            R.string.title_add_matter,
            PracticeCatalog.formTextSpecFor(PracticeSector.BUSINESS_FINANCE_TECH, PracticeArea.MERGERS_ACQUISITIONS).addHeaderRes,
        )
        assertEquals(
            R.string.title_add_case,
            PracticeCatalog.formTextSpecFor(null, null).addHeaderRes,
        )
        assertNull(PracticeArea.fromStorageKey("unknown_practice"))
    }

    @Test
    fun groupingSummarizesAndFiltersBySectorAndPracticeArea() {
        val today = LocalDate.of(2027, 1, 1)
        val cases = listOf(
            LegalCase(
                id = 1L,
                title = "Project Orion Acquisition",
                caseNumber = "MA-01",
                court = "Delaware Chancery",
                clientName = "Meridian Inc.",
                practiceSector = PracticeSector.BUSINESS_FINANCE_TECH,
                practiceArea = PracticeArea.MERGERS_ACQUISITIONS,
                nextDate = today,
            ),
            LegalCase(
                id = 2L,
                title = "State vs. Arora",
                caseNumber = "CR-19",
                court = "District Court",
                clientName = "Karan Arora",
                practiceSector = PracticeSector.LITIGATION_DISPUTES,
                practiceArea = PracticeArea.CRIMINAL_DEFENSE,
                nextDate = today.plusDays(1),
            ),
            LegalCase(
                id = 3L,
                title = "Coast Guard Vessel Claim",
                caseNumber = "ADM-07",
                court = "Maritime Tribunal",
                clientName = "Pacific Lines",
                practiceSector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
                practiceArea = PracticeArea.ADMIRALTY_MARITIME,
                nextDate = today.plusDays(3),
            ),
        )

        val summary = CaseGrouping.summarizeDiary(cases, today)
        assertEquals(
            listOf(
                PracticeSector.BUSINESS_FINANCE_TECH,
                PracticeSector.LITIGATION_DISPUTES,
                PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
            ),
            summary.activeSectors,
        )

        val corporateOnly = CaseGrouping.filterAndGroup(
            cases = cases,
            today = today,
            query = "",
            selectedSector = PracticeSector.BUSINESS_FINANCE_TECH,
        )
        assertEquals(listOf(1L), corporateOnly.today.map { it.id })
        assertTrue(corporateOnly.tomorrow.isEmpty())
        assertTrue(corporateOnly.upcoming.isEmpty())

        val maritimeOnly = CaseGrouping.filterAndGroup(
            cases = cases,
            today = today,
            query = "",
            selectedArea = PracticeArea.ADMIRALTY_MARITIME,
        )
        assertEquals(listOf(3L), maritimeOnly.upcoming.map { it.id })
    }
}
