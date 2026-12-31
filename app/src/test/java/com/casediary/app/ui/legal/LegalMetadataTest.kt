package com.casediary.app.ui.legal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegalMetadataTest {

    @Test
    fun bundledLibrariesListIsCompleteAndUnique() {
        val ids = bundledLibraries.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(ids.contains("hind_font"))
        assertTrue(ids.contains("kotlin_std_coroutines"))
        assertTrue(ids.contains("jetpack_compose"))
        assertTrue(ids.contains("navigation_compose"))
        assertTrue(ids.contains("room_sqlite"))
        assertTrue(ids.contains("workmanager"))
        assertTrue(ids.contains("androidx_core"))
        assertTrue(ids.contains("annotations_guava"))
    }

    @Test
    fun legalDocumentTypesCoverPrivacyAndTerms() {
        assertEquals(listOf(LegalDocumentType.PRIVACY_POLICY, LegalDocumentType.TERMS_OF_USE), LegalDocumentType.entries)
        assertFalse(bundledLibraries.any { it.id.isBlank() })
    }
}
