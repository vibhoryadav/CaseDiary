package com.casediary.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CaseDao {
    @Query("SELECT * FROM cases ORDER BY next_date ASC, id ASC")
    fun observeCasesSortedByDate(): Flow<List<CaseEntity>>

    @Query("SELECT * FROM cases WHERE is_closed = 0 AND next_date = :epochDay ORDER BY next_date ASC, id ASC")
    suspend fun getActiveCasesForDate(epochDay: Long): List<CaseEntity>

    @Query("SELECT * FROM cases WHERE id = :caseId")
    fun observeCaseById(caseId: Long): Flow<CaseEntity?>

    @Query("SELECT * FROM cases WHERE id = :caseId")
    suspend fun getCaseById(caseId: Long): CaseEntity?

    @Query("SELECT * FROM hearings WHERE case_id = :caseId ORDER BY recorded_at_epoch_millis DESC, id DESC")
    fun observeHearingsForCase(caseId: Long): Flow<List<HearingEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCase(entity: CaseEntity): Long

    @Update
    suspend fun updateCase(entity: CaseEntity): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHearing(entity: HearingEntity): Long

    @Transaction
    suspend fun updatePreservingState(
        entity: CaseEntity,
        updatedAtEpochMillis: Long,
    ): Boolean {
        val existing = getCaseById(entity.id) ?: return false
        return updateCase(
            entity.copy(
                isClosed = existing.isClosed,
                closedAtEpochMillis = existing.closedAtEpochMillis,
                createdAtEpochMillis = existing.createdAtEpochMillis,
                updatedAtEpochMillis = updatedAtEpochMillis,
            ),
        ) > 0
    }

    @Transaction
    suspend fun recordHearingAndUpdateCase(
        caseId: Long,
        summary: String,
        nextDateEpochDay: Long,
        recordedAtEpochMillis: Long,
    ): Boolean {
        val existing = getCaseById(caseId) ?: return false
        if (existing.isClosed) return false

        insertHearing(
            HearingEntity(
                caseId = caseId,
                hearingDateEpochDay = existing.nextDateEpochDay,
                summary = summary,
                nextDateEpochDay = nextDateEpochDay,
                recordedAtEpochMillis = recordedAtEpochMillis,
            ),
        )
        return updateCase(
            existing.copy(
                nextDateEpochDay = nextDateEpochDay,
                updatedAtEpochMillis = recordedAtEpochMillis,
            ),
        ) > 0
    }

    @Transaction
    suspend fun closeCaseWithOptionalNote(
        caseId: Long,
        closingNote: String?,
        closedAtEpochMillis: Long,
    ): Boolean {
        val existing = getCaseById(caseId) ?: return false
        if (existing.isClosed) return false

        val noteText = closingNote?.trim().orEmpty().ifEmpty { DEFAULT_CLOSED_SUMMARY }
        insertHearing(
            HearingEntity(
                caseId = caseId,
                hearingDateEpochDay = existing.nextDateEpochDay,
                summary = noteText,
                nextDateEpochDay = null,
                recordedAtEpochMillis = closedAtEpochMillis,
            ),
        )
        return updateCase(
            existing.copy(
                isClosed = true,
                closedAtEpochMillis = closedAtEpochMillis,
                updatedAtEpochMillis = closedAtEpochMillis,
            ),
        ) > 0
    }

    @Transaction
    suspend fun reopenCase(
        caseId: Long,
        nextDateEpochDay: Long,
        reopenedAtEpochMillis: Long,
    ): Boolean {
        val existing = getCaseById(caseId) ?: return false
        if (!existing.isClosed) return false

        return updateCase(
            existing.copy(
                isClosed = false,
                closedAtEpochMillis = null,
                nextDateEpochDay = nextDateEpochDay,
                updatedAtEpochMillis = reopenedAtEpochMillis,
            ),
        ) > 0
    }

    @Query("DELETE FROM cases WHERE id = :caseId")
    suspend fun deleteCaseById(caseId: Long): Int

    @Query("DELETE FROM hearings")
    suspend fun deleteAllHearings(): Int

    @Query("DELETE FROM cases")
    suspend fun deleteAllCases(): Int

    @Transaction
    suspend fun deleteAllData() {
        deleteAllHearings()
        deleteAllCases()
    }

    companion object {
        const val DEFAULT_CLOSED_SUMMARY = "Case marked closed"
    }
}
