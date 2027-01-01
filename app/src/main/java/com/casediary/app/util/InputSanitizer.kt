package com.casediary.app.util

import java.text.Normalizer

object InputLimits {
    const val TITLE_MAX = 200
    const val CASE_NUMBER_MAX = 80
    const val CNR_MAX = 32
    const val COURT_MAX = 160
    const val COURT_ROOM_MAX = 80
    const val CLIENT_NAME_MAX = 120
    const val OPPOSING_COUNSEL_MAX = 120
    const val STAGE_MAX = 48
    const val PHONE_RAW_MAX = 32
    const val NOTES_MAX = 2000
    const val HEARING_SUMMARY_MAX = 2000
    const val CLOSING_NOTE_MAX = 500
    const val TASK_TITLE_MAX = 120
    const val SEARCH_QUERY_MAX = 120
}

object InputSanitizer {

    private const val CODEPOINT_ZWNJ = 0x200C
    private const val CODEPOINT_ZWJ = 0x200D
    private const val CODEPOINT_LINE_SEPARATOR = 0x2028
    private const val CODEPOINT_PARAGRAPH_SEPARATOR = 0x2029

    /**
     * Strips disallowed control chars during typing while preserving spaces and surrogate pairs.
     */
    fun filterTypingSingleLine(raw: String, maxLength: Int): String =
        processCodePoints(raw = raw, maxLength = maxLength, multiline = false)

    /**
     * Normalizes newlines and strips disallowed control chars during multiline typing.
     */
    fun filterTypingMultiline(raw: String, maxLength: Int): String =
        processCodePoints(raw = raw, maxLength = maxLength, multiline = true)

    /**
     * Trims, NFC-normalizes Unicode, strips disallowed control chars, normalizes Unicode line
     * breaks to spaces, and enforces max length without splitting surrogate pairs.
     */
    fun sanitizeSingleLine(raw: String, maxLength: Int): String =
        sanitizeNormalized(raw = raw, maxLength = maxLength, multiline = false)

    /**
     * Trims, NFC-normalizes Unicode, preserves clean line breaks, strips disallowed control
     * chars, and enforces max length without splitting surrogate pairs.
     */
    fun sanitizeMultiline(raw: String, maxLength: Int): String =
        sanitizeNormalized(raw = raw, maxLength = maxLength, multiline = true)

    private fun sanitizeNormalized(
        raw: String,
        maxLength: Int,
        multiline: Boolean,
    ): String {
        if (maxLength <= 0 || raw.isEmpty()) return ""
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFC)
        val cleaned = processCodePoints(
            raw = normalized,
            maxLength = Int.MAX_VALUE,
            multiline = multiline,
        ).trim()
        if (cleaned.length <= maxLength) return cleaned
        return truncateSafely(cleaned, maxLength).trimEnd()
    }

    private fun truncateSafely(value: String, maxLength: Int): String {
        if (maxLength <= 0 || value.isEmpty()) return ""
        if (value.length <= maxLength) return value
        var end = maxLength
        if (end > 0 && Character.isHighSurrogate(value[end - 1])) {
            end--
        }
        return value.substring(0, end)
    }

    private fun processCodePoints(
        raw: String,
        maxLength: Int,
        multiline: Boolean,
    ): String {
        if (maxLength <= 0 || raw.isEmpty()) return ""
        val builder = StringBuilder(minOf(raw.length, maxLength))
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (Character.isLowSurrogate(ch)) {
                i++
                continue
            }
            val codePoint: Int
            val charCount: Int
            if (Character.isHighSurrogate(ch)) {
                if (i + 1 < raw.length && Character.isLowSurrogate(raw[i + 1])) {
                    codePoint = Character.toCodePoint(ch, raw[i + 1])
                    charCount = 2
                } else {
                    i++
                    continue
                }
            } else {
                codePoint = ch.code
                charCount = 1
            }

            if (codePoint == '\r'.code && i + 1 < raw.length && raw[i + 1] == '\n') {
                i++
            }

            val mapped = mapCodePoint(codePoint, multiline)
            if (mapped != null) {
                val neededChars = Character.charCount(mapped)
                if (builder.length + neededChars > maxLength) break
                builder.appendCodePoint(mapped)
            }
            i += charCount
        }
        return builder.toString()
    }

    private fun mapCodePoint(codePoint: Int, multiline: Boolean): Int? {
        return when (codePoint) {
            '\r'.code, '\n'.code, CODEPOINT_LINE_SEPARATOR, CODEPOINT_PARAGRAPH_SEPARATOR ->
                if (multiline) '\n'.code else ' '.code
            '\t'.code -> ' '.code
            CODEPOINT_ZWNJ, CODEPOINT_ZWJ -> codePoint
            else -> if (isDisallowedCodePoint(codePoint)) null else codePoint
        }
    }

    private fun isDisallowedCodePoint(codePoint: Int): Boolean {
        val type = Character.getType(codePoint)
        return Character.isISOControl(codePoint) ||
            type == Character.FORMAT.toInt() ||
            type == Character.PRIVATE_USE.toInt()
    }
}
