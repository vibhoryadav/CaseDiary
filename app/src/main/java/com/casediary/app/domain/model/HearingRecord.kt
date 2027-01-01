package com.casediary.app.domain.model

import java.time.LocalDate

data class HearingRecord(
    val id: Long = 0L,
    val caseId: Long,
    val hearingDate: LocalDate,
    val summary: String,
    val nextDate: LocalDate?,
    val stage: String = "",
    val recordedAtEpochMillis: Long = 0L,
)
