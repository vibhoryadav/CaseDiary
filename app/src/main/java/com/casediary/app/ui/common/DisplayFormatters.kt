package com.casediary.app.ui.common

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.casediary.app.R
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeCatalog
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.domain.model.PracticeTerminologyMode
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.util.CauseListShareStrings
import com.casediary.app.util.DateFormatters
import java.time.LocalDate

@Composable
fun displayDate(date: LocalDate): String {
    val configuration = LocalConfiguration.current
    val locale = LocaleContextHelper.resolveDisplayLocale(configuration.locales)
    return DateFormatters.formatDisplayDate(date, locale)
}

fun buildShareStrings(
    context: Context,
    sector: PracticeSector? = null,
    area: PracticeArea? = null,
): CauseListShareStrings {
    val mode = PracticeCatalog.terminologyModeFor(sector = sector, area = area)
    val spec = PracticeCatalog.formTextSpecFor(sector = sector, area = area)
    val useMatterTemplates = mode != PracticeTerminologyMode.DEFAULT_GENERAL &&
        mode != PracticeTerminologyMode.LITIGATION_ADR
    return CauseListShareStrings(
        headerTemplate = context.getString(R.string.cause_list_header),
        overdueHeader = context.getString(R.string.cause_list_overdue_heading),
        todayHeader = context.getString(R.string.cause_list_today_heading),
        lineCourtRoomTemplate = context.getString(R.string.cause_list_court_room),
        lineCourtOnlyTemplate = "%1\$s",
        lineStageSuffixTemplate = context.getString(R.string.cause_list_stage_suffix),
        lineNumberPrefixTemplate = context.getString(R.string.cause_list_number_prefix),
        urgentMarker = context.getString(R.string.cause_list_urgent_marker),
        briefTitleTemplate = context.getString(
            if (useMatterTemplates) R.string.brief_matter_title_template else R.string.brief_title_template,
        ),
        briefCourtLabel = if (useMatterTemplates) {
            "${context.getString(spec.detailForumLabelRes)}: %1\$s"
        } else {
            context.getString(R.string.brief_court_label)
        },
        briefCourtRoomLabel = if (useMatterTemplates) {
            "${context.getString(spec.detailRoomLabelRes)}: %1\$s"
        } else {
            context.getString(R.string.brief_court_room_label)
        },
        briefCaseNoLabel = if (useMatterTemplates) {
            "${context.getString(spec.detailNumberLabelRes)}: %1\$s"
        } else {
            context.getString(R.string.brief_case_no_label)
        },
        briefCnrLabel = if (useMatterTemplates) {
            "${context.getString(spec.detailRefIdLabelRes)}: %1\$s"
        } else {
            context.getString(R.string.brief_cnr_label)
        },
        briefStageLabel = context.getString(R.string.brief_stage_label),
        briefDateLabel = if (useMatterTemplates) {
            "${context.getString(spec.detailActiveDateLabelRes)}: %1\$s"
        } else {
            context.getString(R.string.brief_date_label)
        },
        briefStatusClosed = context.getString(R.string.brief_status_closed),
        briefPracticeLabel = context.getString(R.string.brief_practice_label),
    )
}
