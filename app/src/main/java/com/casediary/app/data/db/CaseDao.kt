package com.casediary.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.Locale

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

    @Query("SELECT * FROM case_tasks WHERE case_id = :caseId ORDER BY is_completed ASC, created_at_epoch_millis ASC, id ASC")
    fun observeTasksForCase(caseId: Long): Flow<List<CaseTaskEntity>>

    @Query("SELECT title FROM case_tasks WHERE case_id = :caseId")
    suspend fun getTaskTitlesForCase(caseId: Long): List<String>

    @Query("SELECT * FROM case_tasks ORDER BY is_completed ASC, created_at_epoch_millis ASC, id ASC")
    fun observeAllCaseTasks(): Flow<List<CaseTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCase(entity: CaseEntity): Long

    @Update
    suspend fun updateCase(entity: CaseEntity): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHearing(entity: HearingEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTask(entity: CaseTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTasks(entities: List<CaseTaskEntity>): List<Long>

    @Transaction
    suspend fun insertMissingTasksForCase(
        caseId: Long,
        cleanTitles: List<String>,
        createdAtEpochMillis: Long,
    ): Int {
        getCaseById(caseId) ?: return -1
        val existingLower = getTaskTitlesForCase(caseId)
            .map { it.trim().lowercase(Locale.ROOT) }
            .toMutableSet()
        val toInsert = mutableListOf<CaseTaskEntity>()
        cleanTitles.forEach { rawTitle ->
            val title = rawTitle.trim()
            val key = title.lowercase(Locale.ROOT)
            if (title.isNotEmpty() && key !in existingLower) {
                existingLower.add(key)
                toInsert.add(
                    CaseTaskEntity(
                        caseId = caseId,
                        title = title,
                        isCompleted = false,
                        createdAtEpochMillis = createdAtEpochMillis + toInsert.size,
                    ),
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            insertTasks(toInsert)
        }
        return toInsert.size
    }

    @Query("UPDATE case_tasks SET is_completed = :completed WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: Long, completed: Boolean): Int

    @Query("DELETE FROM case_tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long): Int

    @Query("UPDATE cases SET is_urgent = :isUrgent, updated_at_epoch_millis = :updatedAtEpochMillis WHERE id = :caseId")
    suspend fun setCaseUrgent(
        caseId: Long,
        isUrgent: Boolean,
        updatedAtEpochMillis: Long,
    ): Int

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
    ): Boolean = recordHearingAndUpdateCaseWithStage(
        caseId = caseId,
        summary = summary,
        nextDateEpochDay = nextDateEpochDay,
        stage = "",
        updateCaseStage = false,
        recordedAtEpochMillis = recordedAtEpochMillis,
    )

    @Transaction
    suspend fun recordHearingAndUpdateCaseWithStage(
        caseId: Long,
        summary: String,
        nextDateEpochDay: Long,
        stage: String,
        updateCaseStage: Boolean,
        recordedAtEpochMillis: Long,
    ): Boolean {
        val existing = getCaseById(caseId) ?: return false
        if (existing.isClosed) return false

        val cleanStage = stage.trim()
        val effectiveStage = if (updateCaseStage) cleanStage else existing.stage
        insertHearing(
            HearingEntity(
                caseId = caseId,
                hearingDateEpochDay = existing.nextDateEpochDay,
                summary = summary,
                nextDateEpochDay = nextDateEpochDay,
                stage = cleanStage,
                recordedAtEpochMillis = recordedAtEpochMillis,
            ),
        )
        return updateCase(
            existing.copy(
                nextDateEpochDay = nextDateEpochDay,
                stage = effectiveStage,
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
                stage = existing.stage,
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

    @Query("DELETE FROM case_tasks")
    suspend fun deleteAllTasks(): Int

    @Query("DELETE FROM hearings")
    suspend fun deleteAllHearings(): Int

    @Query("DELETE FROM cases")
    suspend fun deleteAllCases(): Int

    @Transaction
    suspend fun deleteAllData() {
        deleteAllTasks()
        deleteAllHearings()
        deleteAllCases()
    }

    companion object {
        const val DEFAULT_CLOSED_SUMMARY = "Case marked closed"
    }
}
