package com.casediary.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneFormatterTest {

    @Test
    fun emptyAndBlankReturnEmpty() {
        assertEquals(PhoneParseResult.Empty, PhoneFormatter.normalize(null))
        assertEquals(PhoneParseResult.Empty, PhoneFormatter.normalize(""))
        assertEquals(PhoneParseResult.Empty, PhoneFormatter.normalize("   \t \u200E "))
    }

    @Test
    fun normalizesCommonIndianAndPastedFormatsToCanonicalE164Idempotently() {
        val expected = PhoneParseResult.Valid("+919810012345")
        listOf(
            "9810012345",
            "098100 12345",
            "098100\u00A012345",
            "98100-12345",
            "98100\u201312345",
            "+91 98100 12345",
            "+91-98100-12345",
            "919810012345",
            "0091 9810012345",
            "(981) 001.2345",
            "\u202A+91\u00A098100\u201312345\u202C",
        ).forEach { input ->
            val result = PhoneFormatter.normalize(input)
            assertEquals("Failed for input: $input", expected, result)
            // Idempotent when editing canonical stored format
            assertEquals(expected, PhoneFormatter.normalize((result as PhoneParseResult.Valid).normalized))
        }
        assertEquals(
            PhoneParseResult.Valid("+911123456789"),
            PhoneFormatter.normalize("(011) 2345-6789"),
        )
    }

    @Test
    fun acceptsValidInternationalNumbers() {
        assertEquals(
            PhoneParseResult.Valid("+447700900077"),
            PhoneFormatter.normalize("+44 7700 900077"),
        )
        assertEquals(
            PhoneParseResult.Valid("+14155550100"),
            PhoneFormatter.normalize("+1 (415) 555-0100"),
        )
    }

    @Test
    fun rejectsMalformedTooShortAndTooLongInputs() {
        listOf(
            "abc",
            "98100abc45",
            "12345",
            "0000000000",
            "910981001234",
            "9810+12345",
            "++919810012345",
            "+012345678",
            "00012345678",
            "+919810012345999999",
            "---",
        ).forEach { invalid ->
            assertEquals("Expected Invalid for: $invalid", PhoneParseResult.Invalid, PhoneFormatter.normalize(invalid))
        }
    }
}
