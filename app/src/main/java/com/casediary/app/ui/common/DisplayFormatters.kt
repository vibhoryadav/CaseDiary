package com.casediary.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.util.DateFormatters
import java.time.LocalDate

@Composable
fun displayDate(date: LocalDate): String {
    val configuration = LocalConfiguration.current
    val locale = LocaleContextHelper.resolveDisplayLocale(configuration.locales)
    return DateFormatters.formatDisplayDate(date, locale)
}
