package com.casediary.app.util

import com.casediary.app.domain.model.LegalCase
import java.time.LocalDate
import java.util.Locale

data class CauseListShareStrings(
    val headerTemplate: String,
    val overdueHeader: String,
    val todayHeader: String,
    val lineCourtRoomTemplate: String,
    val lineCourtOnlyTemplate: String,
    val lineStageSuffixTemplate: String,
    val lineNumberPrefixTemplate: String,
    val urgentMarker: String,
    val briefTitleTemplate: String,
    val briefCourtLabel: String,
    val briefCourtRoomLabel: String,
    val briefCaseNoLabel: String,
    val briefCnrLabel: String,
    val briefStageLabel: String,
    val briefDateLabel: String,
    val briefStatusClosed: String,
    val briefPracticeLabel: String = "Practice Area: %1\$s",
) {
    companion object {
        fun englishDefaults(): CauseListShareStrings = CauseListShareStrings(
            headerTemplate = "Cause List (%1\$s)",
            overdueHeader = "Overdue Matters",
            todayHeader = "Today's Hearings",
            lineCourtRoomTemplate = "%1\$s (%2\$s)",
            lineCourtOnlyTemplate = "%1\$s",
            lineStageSuffixTemplate = "%1\$s",
            lineNumberPrefixTemplate = "[%1\$s]",
            urgentMarker = "[URGENT]",
            briefTitleTemplate = "Case Brief: %1\$s",
            briefCourtLabel = "Court: %1\$s",
            briefCourtRoomLabel = "Bench / Room: %1\$s",
            briefCaseNoLabel = "Case No.: %1\$s",
            briefCnrLabel = "CNR: %1\$s",
            briefStageLabel = "Stage: %1\$s",
            briefDateLabel = "Next Date: %1\$s",
            briefStatusClosed = "Status: Closed",
            briefPracticeLabel = "Practice Area: %1\$s",
        )
    }
}

object CaseBriefShareHelper {

    fun formatDailyCauseList(
        today: LocalDate,
        overdueCases: List<LegalCase>,
        todayCases: List<LegalCase>,
        locale: Locale = Locale.ENGLISH,
        strings: CauseListShareStrings = CauseListShareStrings.englishDefaults(),
    ): String {
        val dateText = DateFormatters.formatDisplayDate(today, locale)
        val lines = mutableListOf(String.format(locale, strings.headerTemplate, dateText))

        fun appendSection(title: String, items: List<LegalCase>) {
            if (items.isEmpty()) return
            lines.add("")
            lines.add(title)
            items.forEachIndexed { index, item ->
                val prefixTokens = buildList {
                    if (item.isUrgent) {
                        val urgent = strings.urgentMarker.trim()
                        if (urgent.isNotEmpty()) add(urgent)
                    }
                    if (item.caseNumber.isNotBlank()) {
                        val formattedNum = String.format(locale, strings.lineNumberPrefixTemplate, item.caseNumber).trim()
                        if (formattedNum.isNotEmpty()) add(formattedNum)
                    }
                }
                val prefix = if (prefixTokens.isEmpty()) "" else prefixTokens.joinToString(" ") + " "
                val courtPart = if (item.courtRoom.isNotBlank()) {
                    String.format(locale, strings.lineCourtRoomTemplate, item.court, item.courtRoom)
                } else {
                    String.format(locale, strings.lineCourtOnlyTemplate, item.court)
                }
                val stagePart = if (item.stage.isNotBlank()) {
                    val cleanStage = String.format(locale, strings.lineStageSuffixTemplate, item.stage)
                        .trim()
                        .removePrefix("•")
                        .trim()
                    if (cleanStage.isNotEmpty()) " • $cleanStage" else ""
                } else {
                    ""
                }
                val datePart = DateFormatters.formatDisplayDate(item.nextDate, locale)
                lines.add("${index + 1}. $prefix${item.title} — $courtPart$stagePart ($datePart)")
            }
        }

        appendSection(strings.overdueHeader, overdueCases)
        appendSection(strings.todayHeader, todayCases)
        return lines.joinToString("\n")
    }

    /**
     * Formats an external case brief without private counsel notes or client phone numbers.
     */
    fun formatCaseBrief(
        legalCase: LegalCase,
        locale: Locale = Locale.ENGLISH,
        strings: CauseListShareStrings = CauseListShareStrings.englishDefaults(),
        practiceDisplayLabel: String? = null,
    ): String {
        val lines = mutableListOf(
            String.format(locale, strings.briefTitleTemplate, legalCase.title),
        )
        if (!practiceDisplayLabel.isNullOrBlank()) {
            lines.add(String.format(locale, strings.briefPracticeLabel, practiceDisplayLabel))
        }
        if (legalCase.caseNumber.isNotBlank()) {
            lines.add(String.format(locale, strings.briefCaseNoLabel, legalCase.caseNumber))
        }
        if (!legalCase.cnr.isNullOrBlank()) {
            lines.add(String.format(locale, strings.briefCnrLabel, legalCase.cnr))
        }
        lines.add(String.format(locale, strings.briefCourtLabel, legalCase.court))
        if (legalCase.courtRoom.isNotBlank()) {
            lines.add(String.format(locale, strings.briefCourtRoomLabel, legalCase.courtRoom))
        }
        if (legalCase.stage.isNotBlank()) {
            lines.add(String.format(locale, strings.briefStageLabel, legalCase.stage))
        }
        if (legalCase.isClosed) {
            lines.add(strings.briefStatusClosed)
        } else {
            lines.add(
                String.format(
                    locale,
                    strings.briefDateLabel,
                    DateFormatters.formatDisplayDate(legalCase.nextDate, locale),
                ),
            )
        }
        return lines.joinToString("\n")
    }
}
