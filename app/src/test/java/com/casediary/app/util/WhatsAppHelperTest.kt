package com.casediary.app.util

import com.casediary.app.domain.model.LegalCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class WhatsAppHelperTest {

    @Test
    fun extractDigitsAcceptsValidFormatsAndRejectsBlankOrInvalidPhones() {
        assertEquals("919810012345", WhatsAppHelper.extractDigitsForWhatsApp("098100 12345"))
        assertEquals("919810012345", WhatsAppHelper.extractDigitsForWhatsApp("+91-98100-12345"))
        assertEquals("447700900077", WhatsAppHelper.extractDigitsForWhatsApp("+44 7700 900077"))
        assertNull(WhatsAppHelper.extractDigitsForWhatsApp(null))
        assertNull(WhatsAppHelper.extractDigitsForWhatsApp("   "))
        assertNull(WhatsAppHelper.extractDigitsForWhatsApp("invalid-phone"))
    }

    @Test
    fun buildHearingDraftIncludesCaseDetailsAndExcludesConfidentialNotes() {
        val activeCase = LegalCase(
            id = 1L,
            title = "Sharma vs. Verma",
            caseNumber = "CS/218/2026",
            court = "District Court, Saket",
            clientName = "Rajesh Sharma",
            phone = "+919810012345",
            nextDate = LocalDate.of(2026, 12, 31),
            notes = "Secret settlement limit 5L",
        )

        val draft = WhatsAppHelper.formatHearingDraft(activeCase, Locale.ENGLISH)
        assertTrue(draft.contains("Rajesh Sharma"))
        assertTrue(draft.contains("Sharma vs. Verma"))
        assertTrue(draft.contains("CS/218/2026"))
        assertTrue(draft.contains("District Court, Saket"))
        assertTrue(draft.contains("31 Dec 2026"))
        assertFalse(draft.contains("Secret settlement limit"))

        val closedCase = activeCase.copy(isClosed = true)
        val closedDraft = WhatsAppHelper.formatHearingDraft(closedCase, Locale.ENGLISH)
        assertTrue(closedDraft.contains("update regarding your case"))
        assertFalse(closedDraft.contains("Secret settlement limit"))
    }

    @Test
    fun buildHearingDraftHandlesBlankClientNameAndBlankCaseNumberCleanly() {
        val minimalCase = LegalCase(
            id = 2L,
            title = "State vs. Arora",
            caseNumber = "",
            court = "Tis Hazari Courts",
            clientName = "",
            phone = "+919810012345",
            nextDate = LocalDate.of(2027, 1, 5),
        )

        val draft = WhatsAppHelper.formatHearingDraft(minimalCase, Locale.ENGLISH)
        assertEquals(
            "Hello, reminder for your hearing in State vs. Arora before Tis Hazari Courts on 05 Jan 2027.",
            draft,
        )
        assertFalse(draft.contains("()"))
        assertFalse(draft.contains("Hello ,"))

        val withNumberOnly = minimalCase.copy(caseNumber = "CR/42/2026")
        assertEquals(
            "Hello, reminder for your hearing in State vs. Arora (CR/42/2026) before Tis Hazari Courts on 05 Jan 2027.",
            WhatsAppHelper.formatHearingDraft(withNumberOnly, Locale.ENGLISH),
        )

        val closedMinimal = minimalCase.copy(clientName = "Meera Nair", isClosed = true)
        assertEquals(
            "Hello Meera Nair, update regarding your case State vs. Arora before Tis Hazari Courts.",
            WhatsAppHelper.formatHearingDraft(closedMinimal, Locale.ENGLISH),
        )
    }
}
