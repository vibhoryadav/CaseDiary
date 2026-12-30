package com.casediary.app.domain.model

import java.time.LocalDate

data class LegalCase(
    val id: Long = 0L,
    val title: String,
    val caseNumber: String,
    val cnr: String? = null,
    val court: String,
    val clientName: String,
    val phone: String? = null,
    val nextDate: LocalDate,
    val notes: String = "",
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
)
