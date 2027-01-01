package com.casediary.app.domain.model

import java.time.LocalDate

data class LegalCase(
    val id: Long = 0L,
    val title: String,
    val caseNumber: String,
    val cnr: String? = null,
    val court: String,
    val courtRoom: String = "",
    val clientName: String,
    val opposingCounsel: String = "",
    val phone: String? = null,
    val stage: String = "",
    val practiceSector: PracticeSector? = null,
    val practiceArea: PracticeArea? = null,
    val isUrgent: Boolean = false,
    val nextDate: LocalDate,
    val notes: String = "",
    val isClosed: Boolean = false,
    val closedAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
) {
    val resolvedSector: PracticeSector?
        get() = practiceArea?.sector ?: practiceSector
}
