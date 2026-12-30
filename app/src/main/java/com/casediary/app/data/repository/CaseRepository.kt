package com.casediary.app.data.repository

import com.casediary.app.data.db.CaseDao
import com.casediary.app.data.db.CaseEntity
import com.casediary.app.domain.model.HearingRecord
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import com.casediary.app.util.PhoneFormatter
import com.casediary.app.util.PhoneParseResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate

interface CaseRepository {
    fun observeCasesSortedByDate(): Flow<List<LegalCase>>
    fun observeCaseById(caseId: Long): Flow<LegalCase?>
    fun observeHearingsForCase(caseId: Long): Flow<List<HearingRecord>>
    suspend fun getCaseById(caseId: Long): LegalCase?
    suspend fun getActiveCasesForDate(date: LocalDate): List<LegalCase>
    suspend fun saveCase(legalCase: LegalCase): Long
    suspend fun recordHearingUpdate(caseId: Long, summary: String, nextDate: LocalDate): Boolean
    suspend fun closeCase(caseId: Long, closingNote: String? = null): Boolean
    suspend fun reopenCase(caseId: Long, nextDate: LocalDate): Boolean
    suspend fun deleteCase(caseId: Long): Boolean
    suspend fun deleteAllData()
}

class OfflineCaseRepository(
    private val caseDao: CaseDao,
    private val clock: Clock = Clock.systemUTC(),
) : CaseRepository {

    override fun observeCasesSortedByDate(): Flow<List<LegalCase>> {
        return caseDao.observeCasesSortedByDate().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeCaseById(caseId: Long): Flow<LegalCase?> {
        return caseDao.observeCaseById(caseId).map { it?.toDomain() }
    }

    override fun observeHearingsForCase(caseId: Long): Flow<List<HearingRecord>> {
        return caseDao.observeHearingsForCase(caseId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getCaseById(caseId: Long): LegalCase? {
        return caseDao.getCaseById(caseId)?.toDomain()
    }

    override suspend fun getActiveCasesForDate(date: LocalDate): List<LegalCase> {
        return caseDao.getActiveCasesForDate(date.toEpochDay()).map { it.toDomain() }
    }

    override suspend fun saveCase(legalCase: LegalCase): Long {
        val sanitizedTitle = InputSanitizer.sanitizeSingleLine(legalCase.title, InputLimits.TITLE_MAX)
        val sanitizedCaseNumber = InputSanitizer.sanitizeSingleLine(legalCase.caseNumber, InputLimits.CASE_NUMBER_MAX)
        val sanitizedCourt = InputSanitizer.sanitizeSingleLine(legalCase.court, InputLimits.COURT_MAX)
        val sanitizedClientName = InputSanitizer.sanitizeSingleLine(legalCase.clientName, InputLimits.CLIENT_NAME_MAX)
        val sanitizedCnr = legalCase.cnr
            ?.let { InputSanitizer.sanitizeSingleLine(it, InputLimits.CNR_MAX) }
            ?.ifEmpty { null }
        val sanitizedPhone = when (val phoneResult = PhoneFormatter.normalize(legalCase.phone)) {
            PhoneParseResult.Empty -> null
            is PhoneParseResult.Valid -> phoneResult.normalized
            PhoneParseResult.Invalid -> throw IllegalArgumentException("Invalid phone number format")
        }
        val sanitizedNotes = InputSanitizer.sanitizeMultiline(legalCase.notes, InputLimits.NOTES_MAX)

        require(sanitizedTitle.isNotEmpty()) { "Case title cannot be blank" }
        require(sanitizedCaseNumber.isNotEmpty()) { "Case number cannot be blank" }
        require(sanitizedCourt.isNotEmpty()) { "Court name cannot be blank" }
        require(sanitizedClientName.isNotEmpty()) { "Client name cannot be blank" }

        val sanitizedCase = legalCase.copy(
            title = sanitizedTitle,
            caseNumber = sanitizedCaseNumber,
            cnr = sanitizedCnr,
            court = sanitizedCourt,
            clientName = sanitizedClientName,
            phone = sanitizedPhone,
            notes = sanitizedNotes,
        )

        val nowMillis = clock.millis()
        return if (sanitizedCase.id == 0L) {
            val entity = CaseEntity.fromDomain(
                legalCase = sanitizedCase,
                createdAtEpochMillis = nowMillis,
                updatedAtEpochMillis = nowMillis,
            )
            caseDao.insertCase(entity)
        } else {
            val entity = CaseEntity.fromDomain(
                legalCase = sanitizedCase,
                createdAtEpochMillis = sanitizedCase.createdAtEpochMillis,
                updatedAtEpochMillis = nowMillis,
            )
            val updated = caseDao.updatePreservingState(
                entity = entity,
                updatedAtEpochMillis = nowMillis,
            )
            if (!updated) {
                throw IllegalStateException("Case ${sanitizedCase.id} no longer exists")
            }
            sanitizedCase.id
        }
    }

    override suspend fun recordHearingUpdate(
        caseId: Long,
        summary: String,
        nextDate: LocalDate,
    ): Boolean {
        val sanitizedSummary = InputSanitizer.sanitizeMultiline(summary, InputLimits.HEARING_SUMMARY_MAX)
        require(sanitizedSummary.isNotEmpty()) { "Hearing summary cannot be blank" }
        return caseDao.recordHearingAndUpdateCase(
            caseId = caseId,
            summary = sanitizedSummary,
            nextDateEpochDay = nextDate.toEpochDay(),
            recordedAtEpochMillis = clock.millis(),
        )
    }

    override suspend fun closeCase(caseId: Long, closingNote: String?): Boolean {
        val sanitizedNote = closingNote
            ?.let { InputSanitizer.sanitizeMultiline(it, InputLimits.CLOSING_NOTE_MAX) }
            ?.ifEmpty { null }
        return caseDao.closeCaseWithOptionalNote(
            caseId = caseId,
            closingNote = sanitizedNote,
            closedAtEpochMillis = clock.millis(),
        )
    }

    override suspend fun reopenCase(caseId: Long, nextDate: LocalDate): Boolean {
        return caseDao.reopenCase(
            caseId = caseId,
            nextDateEpochDay = nextDate.toEpochDay(),
            reopenedAtEpochMillis = clock.millis(),
        )
    }

    override suspend fun deleteCase(caseId: Long): Boolean {
        return caseDao.deleteCaseById(caseId) > 0
    }

    override suspend fun deleteAllData() {
        caseDao.deleteAllData()
    }
}
