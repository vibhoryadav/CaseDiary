package com.casediary.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.Normalizer

class InputSanitizerTest {

    @Test
    fun normalizesNfdUnicodeToNfcPreservesIndicZwjZwnjAndStripsUnsafeControls() {
        val nfdLatin = Normalizer.normalize("Café Sharma", Normalizer.Form.NFD)
        val nfdDevanagari = Normalizer.normalize("क़ानूनी मामला", Normalizer.Form.NFD)
        val indicWithZwj = "ज्ञ\u200Dत्र\u200C"
        val dirtyInput = "  \u0000\u202E$nfdLatin - $nfdDevanagari $indicWithZwj\u2028LineBreak\t\n\u0007  "

        val cleaned = InputSanitizer.sanitizeSingleLine(dirtyInput, InputLimits.TITLE_MAX)
        assertEquals(
            Normalizer.normalize("Café Sharma - क़ानूनी मामला $indicWithZwj LineBreak", Normalizer.Form.NFC),
            cleaned,
        )
        assertTrue(Normalizer.isNormalized(cleaned, Normalizer.Form.NFC))
        assertFalse(cleaned.contains('\u2028'))
    }

    @Test
    fun multilinePreservesLineBreaksNormalizesCrLfUnicodeLinesAndCapsLength() {
        val huge = "  Line1\r\nLine2\u2028Line3\u2029Line4\u0000  " + "a".repeat(5000)
        val cleaned = InputSanitizer.sanitizeMultiline(huge, InputLimits.NOTES_MAX)
        assertTrue(cleaned.startsWith("Line1\nLine2\nLine3\nLine4"))
        assertEquals(InputLimits.NOTES_MAX, cleaned.length)
    }

    @Test
    fun truncationDoesNotSplitSurrogatePairsAndStripsLoneSurrogates() {
        val emoji = "\uD83D\uDE00" // 2 UTF-16 chars
        val nearLimit = "abc$emoji" // length 5
        val cappedAt4 = InputSanitizer.sanitizeSingleLine(nearLimit, 4)
        assertEquals("abc", cappedAt4)
        assertFalse(Character.isHighSurrogate(cappedAt4.last()))

        val withLoneSurrogate = "abc\uD83Ddef\uDE00"
        assertEquals("abcdef", InputSanitizer.filterTypingSingleLine(withLoneSurrogate, 20))
    }

    @Test
    fun sanitizeIsIdempotentAcrossBoundaryWhitespaceAndHandlesNonPositiveLimits() {
        val boundarySpaces = "abc   def"
        val once = InputSanitizer.sanitizeSingleLine(boundarySpaces, 5)
        val twice = InputSanitizer.sanitizeSingleLine(once, 5)
        assertEquals("abc", once)
        assertEquals(once, twice)

        assertEquals("", InputSanitizer.sanitizeSingleLine("\u0000\u200B  \u202E", 50))
        assertEquals("", InputSanitizer.sanitizeSingleLine("hello", 0))
        assertEquals("", InputSanitizer.filterTypingMultiline("hello", -5))
    }

    @Test
    fun typingFiltersRejectControlCharsAndCapLengthWithoutTrimmingSpacesMidTyping() {
        val typed = "  Hello\u0000\nWorld  "
        assertEquals("  Hello World  ", InputSanitizer.filterTypingSingleLine(typed, 50))
        assertEquals("12345", InputSanitizer.filterTypingSingleLine("123456789", 5))
        assertEquals("Line1\nLine2", InputSanitizer.filterTypingMultiline("Line1\r\nLine2\u0000", 50))
    }
}
