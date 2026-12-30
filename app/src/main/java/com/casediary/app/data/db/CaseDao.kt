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

    @Query("SELECT * FROM cases WHERE id = :caseId")
    fun observeCaseById(caseId: Long): Flow<CaseEntity?>

    @Query("SELECT * FROM cases WHERE id = :caseId")
    suspend fun getCaseById(caseId: Long): CaseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCase(entity: CaseEntity): Long

    @Update
    suspend fun updateCase(entity: CaseEntity): Int

    @Transaction
    suspend fun updatePreservingCreatedAt(
        entity: CaseEntity,
        updatedAtEpochMillis: Long,
    ): Boolean {
        val existing = getCaseById(entity.id) ?: return false
        return updateCase(
            entity.copy(
                createdAtEpochMillis = existing.createdAtEpochMillis,
                updatedAtEpochMillis = updatedAtEpochMillis,
            ),
        ) > 0
    }

    @Query("DELETE FROM cases WHERE id = :caseId")
    suspend fun deleteCaseById(caseId: Long): Int
}
