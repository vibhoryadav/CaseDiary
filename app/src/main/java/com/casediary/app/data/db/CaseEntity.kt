package com.casediary.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
import java.time.LocalDate

@Entity(
    tableName = "cases",
    indices = [
        Index(value = ["next_date"]),
    ],
)
data class CaseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "case_number")
    val caseNumber: String,
    @ColumnInfo(name = "cnr")
    val cnr: String? = null,
    @ColumnInfo(name = "court")
    val court: String,
    @ColumnInfo(name = "court_room", defaultValue = "")
    val courtRoom: String = "",
    @ColumnInfo(name = "client_name")
    val clientName: String,
    @ColumnInfo(name = "opposing_counsel", defaultValue = "")
    val opposingCounsel: String = "",
    @ColumnInfo(name = "phone")
    val phone: String? = null,
    @ColumnInfo(name = "stage", defaultValue = "")
    val stage: String = "",
    @ColumnInfo(name = "practice_sector", defaultValue = "")
    val practiceSectorKey: String = "",
    @ColumnInfo(name = "practice_area", defaultValue = "")
    val practiceAreaKey: String = "",
    @ColumnInfo(name = "is_urgent", defaultValue = "0")
    val isUrgent: Boolean = false,
    @ColumnInfo(name = "next_date")
    val nextDateEpochDay: Long,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "is_closed", defaultValue = "0")
    val isClosed: Boolean = false,
    @ColumnInfo(name = "closed_at_epoch_millis")
    val closedAtEpochMillis: Long? = null,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long,
) {
    fun toDomain(): LegalCase {
        val resolvedArea = PracticeArea.fromStorageKey(practiceAreaKey)
        val resolvedSector = resolvedArea?.sector ?: PracticeSector.fromStorageKey(practiceSectorKey)
        return LegalCase(
            id = id,
            title = title,
            caseNumber = caseNumber,
            cnr = cnr,
            court = court,
            courtRoom = courtRoom,
            clientName = clientName,
            opposingCounsel = opposingCounsel,
            phone = phone,
            stage = stage,
            practiceSector = resolvedSector,
            practiceArea = resolvedArea,
            isUrgent = isUrgent,
            nextDate = LocalDate.ofEpochDay(nextDateEpochDay),
            notes = notes,
            isClosed = isClosed,
            closedAtEpochMillis = closedAtEpochMillis,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }

    companion object {
        fun fromDomain(
            legalCase: LegalCase,
            createdAtEpochMillis: Long = legalCase.createdAtEpochMillis,
            updatedAtEpochMillis: Long = legalCase.updatedAtEpochMillis,
        ): CaseEntity {
            val resolvedArea = legalCase.practiceArea
            val resolvedSector = resolvedArea?.sector ?: legalCase.practiceSector
            return CaseEntity(
                id = legalCase.id,
                title = legalCase.title,
                caseNumber = legalCase.caseNumber,
                cnr = legalCase.cnr,
                court = legalCase.court,
                courtRoom = legalCase.courtRoom,
                clientName = legalCase.clientName,
                opposingCounsel = legalCase.opposingCounsel,
                phone = legalCase.phone,
                stage = legalCase.stage,
                practiceSectorKey = resolvedSector?.storageKey.orEmpty(),
                practiceAreaKey = resolvedArea?.storageKey.orEmpty(),
                isUrgent = legalCase.isUrgent,
                nextDateEpochDay = legalCase.nextDate.toEpochDay(),
                notes = legalCase.notes,
                isClosed = legalCase.isClosed,
                closedAtEpochMillis = legalCase.closedAtEpochMillis,
                createdAtEpochMillis = createdAtEpochMillis,
                updatedAtEpochMillis = updatedAtEpochMillis,
            )
        }
    }
}
