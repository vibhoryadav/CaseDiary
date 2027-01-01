package com.casediary.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.casediary.app.domain.model.CaseTask

@Entity(
    tableName = "case_tasks",
    foreignKeys = [
        ForeignKey(
            entity = CaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["case_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["case_id"]),
    ],
)
data class CaseTaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "case_id")
    val caseId: Long,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "is_completed", defaultValue = "0")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
) {
    fun toDomain(): CaseTask = CaseTask(
        id = id,
        caseId = caseId,
        title = title,
        isCompleted = isCompleted,
        createdAtEpochMillis = createdAtEpochMillis,
    )
}
