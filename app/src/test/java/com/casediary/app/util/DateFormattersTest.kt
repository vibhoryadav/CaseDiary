package com.casediary.app.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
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
    fun formatDisplayDateFormatsCleanly() {
        assertEquals("05 Jan 2027", DateFormatters.formatDisplayDate(LocalDate.of(2027, 1, 5)))
    }
}
