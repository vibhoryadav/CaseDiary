package com.casediary.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatters {

    fun resolveDisplayLocale(locale: Locale): Locale {
        return when (locale.language.lowercase(Locale.ROOT)) {
            "hi" -> Locale.forLanguageTag("hi-IN")
            else -> Locale.ENGLISH
        }
    }

    fun formatDisplayDate(
        date: LocalDate,
        locale: Locale = Locale.getDefault(),
    ): String {
        val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy", resolveDisplayLocale(locale))
        return date.format(formatter)
    }

    fun localDateToUtcMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun utcMillisToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
}
