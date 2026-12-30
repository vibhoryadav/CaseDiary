package com.casediary.app.util

import java.text.Normalizer

sealed interface PhoneParseResult {
    data object Empty : PhoneParseResult
    data class Valid(val normalized: String) : PhoneParseResult
    data object Invalid : PhoneParseResult
}

object PhoneFormatter {

    private const val INDIA_COUNTRY_CODE = "91"
    private const val MIN_E164_DIGITS = 7
    private const val MAX_E164_DIGITS = 15

    /**
     * Accepts common Indian and international phone formats (including pasted NBSP, en/em-dash,
     * and directional format marks) and normalizes valid inputs into one canonical "+<digits>"
     * E.164 format.
     */
    fun normalize(raw: String?): PhoneParseResult {
        if (raw == null) return PhoneParseResult.Empty
        val cleaned = buildString(raw.length) {
            val nfc = Normalizer.normalize(raw, Normalizer.Form.NFC)
            for (ch in nfc) {
                if (Character.getType(ch) != Character.FORMAT.toInt()) {
                    append(ch)
                }
            }
        }.trim()
        if (cleaned.isEmpty()) return PhoneParseResult.Empty

        var sawPlus = false
        val digits = StringBuilder(16)

        for (index in cleaned.indices) {
            val ch = cleaned[index]
            when {
                ch in '0'..'9' -> digits.append(ch)
                ch == '+' -> {
                    if (index != 0 || sawPlus) return PhoneParseResult.Invalid
                    sawPlus = true
                }
                ch.isWhitespace() ||
                    ch == '-' ||
                    ch == '\u2013' ||
                    ch == '\u2014' ||
                    ch == '(' ||
                    ch == ')' ||
                    ch == '.' -> Unit
                else -> return PhoneParseResult.Invalid
            }
        }

        val digitStr = digits.toString()
        if (digitStr.isEmpty()) return PhoneParseResult.Invalid

        return when {
            sawPlus -> {
                if (digitStr.length in MIN_E164_DIGITS..MAX_E164_DIGITS && !digitStr.startsWith("0")) {
                    PhoneParseResult.Valid("+$digitStr")
                } else {
                    PhoneParseResult.Invalid
                }
            }
            digitStr.startsWith("00") -> {
                val international = digitStr.drop(2)
                if (international.length in MIN_E164_DIGITS..MAX_E164_DIGITS && !international.startsWith("0")) {
                    PhoneParseResult.Valid("+$international")
                } else {
                    PhoneParseResult.Invalid
                }
            }
            digitStr.length == 10 && !digitStr.startsWith("0") -> {
                PhoneParseResult.Valid("+$INDIA_COUNTRY_CODE$digitStr")
            }
            digitStr.length == 11 && digitStr.startsWith("0") && digitStr[1] != '0' -> {
                PhoneParseResult.Valid("+$INDIA_COUNTRY_CODE${digitStr.drop(1)}")
            }
            digitStr.length == 12 && digitStr.startsWith(INDIA_COUNTRY_CODE) && digitStr[2] != '0' -> {
                PhoneParseResult.Valid("+$digitStr")
            }
            else -> PhoneParseResult.Invalid
        }
    }
}
