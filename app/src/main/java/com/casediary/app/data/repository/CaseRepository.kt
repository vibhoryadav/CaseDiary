package com.casediary.app.data.repository

import com.casediary.app.data.db.CaseDao
import com.casediary.app.data.db.CaseEntity
import com.casediary.app.domain.model.HearingRecord
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate

interface CaseRepository {
    fun observeCasesSortedByDate(): Flow<List<LegalCase>>
    fun observeCaseById(caseId: Long): Flow<LegalCase?>
    fun observeHearingsForCase(caseId: Long): Flow<List<HearingRecord>>
    suspend fun getCaseById(caseId: Long): LegalCase?
    suspend fun saveCase(legalCase: LegalCase): Long
    suspend fun recordHearingUpdate(caseId: Long, summary: String, nextDate: LocalDate): Boolean
    suspend fun closeCase(caseId: Long, closingNote: String? = null): Boolean
    suspend fun reopenCase(caseId: Long, nextDate: LocalDate): Boolean
    suspend fun deleteCase(caseId: Long): Boolean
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

    override suspend fun saveCase(legalCase: LegalCase): Long {
        val nowMillis = clock.millis()
        return if (legalCase.id == 0L) {
            val entity = CaseEntity.fromDomain(
                legalCase = legalCase,
                createdAtEpochMillis = nowMillis,
                updatedAtEpochMillis = nowMillis,
            )
            caseDao.insertCase(entity)
        } else {
            val entity = CaseEntity.fromDomain(
                legalCase = legalCase,
                createdAtEpochMillis = legalCase.createdAtEpochMillis,
                updatedAtEpochMillis = nowMillis,
            )
            val updated = caseDao.updatePreservingState(
                entity = entity,
                updatedAtEpochMillis = nowMillis,
            )
            if (!updated) {
                throw IllegalStateException("Case ${legalCase.id} no longer exists")
            }
            legalCase.id
        }
    }

    override suspend fun recordHearingUpdate(
        caseId: Long,
        summary: String,
        nextDate: LocalDate,
    ): Boolean {
        val trimmedSummary = summary.trim()
        require(trimmedSummary.isNotEmpty()) { "Hearing summary cannot be blank" }
        return caseDao.recordHearingAndUpdateCase(
            caseId = caseId,
            summary = trimmedSummary,
            nextDateEpochDay = nextDate.toEpochDay(),
            recordedAtEpochMillis = clock.millis(),
        )
    }

    override suspend fun closeCase(caseId: Long, closingNote: String?): Boolean {
        return caseDao.closeCaseWithOptionalNote(
            caseId = caseId,
            closingNote = closingNote,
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
}
