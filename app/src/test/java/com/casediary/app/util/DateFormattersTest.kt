package com.casediary.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale
import java.util.TimeZone

class DateFormattersTest {

    @Test
    fun utcMillisRoundTripPreservesCalendarDateAcrossPositiveAndNegativeOffsets() {
        val originalTz = TimeZone.getDefault()
        try {
            val dates = listOf(
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2028, 2, 29),
            )
            listOf("Asia/Kolkata", "America/New_York", "UTC").forEach { zoneId ->
                TimeZone.setDefault(TimeZone.getTimeZone(zoneId))
                dates.forEach { date ->
                    val millis = DateFormatters.localDateToUtcMillis(date)
                    assertEquals(date, DateFormatters.utcMillisToLocalDate(millis))
                }
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun formatDisplayDateSupportsEnglishAndHindiLocales() {
        val date = LocalDate.of(2027, 1, 5)
        assertEquals("05 Jan 2027", DateFormatters.formatDisplayDate(date, Locale.ENGLISH))

        val hindiFormatted = DateFormatters.formatDisplayDate(date, Locale.forLanguageTag("hi-IN"))
        assertTrue(hindiFormatted.contains("05"))
        assertTrue(hindiFormatted.contains("2027"))
        // Month name should contain Devanagari characters rather than English "Jan"
        assertTrue(hindiFormatted.any { it in '\u0900'..'\u097F' })
    }
}
