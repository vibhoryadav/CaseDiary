package com.casediary.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.casediary.app.domain.model.HearingRecord
import java.time.LocalDate

@Entity(
    tableName = "hearings",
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
data class HearingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "case_id")
    val caseId: Long,
    @ColumnInfo(name = "hearing_date")
    val hearingDateEpochDay: Long,
    @ColumnInfo(name = "summary")
    val summary: String,
    @ColumnInfo(name = "next_date")
    val nextDateEpochDay: Long?,
    @ColumnInfo(name = "stage", defaultValue = "")
    val stage: String = "",
    @ColumnInfo(name = "recorded_at_epoch_millis")
    val recordedAtEpochMillis: Long,
) {
    fun toDomain(): HearingRecord = HearingRecord(
        id = id,
        caseId = caseId,
        hearingDate = LocalDate.ofEpochDay(hearingDateEpochDay),
        summary = summary,
        nextDate = nextDateEpochDay?.let(LocalDate::ofEpochDay),
        stage = stage,
        recordedAtEpochMillis = recordedAtEpochMillis,
    )
}
