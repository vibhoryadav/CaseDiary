package com.casediary.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.casediary.app.domain.model.LegalCase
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
    @ColumnInfo(name = "client_name")
    val clientName: String,
    @ColumnInfo(name = "phone")
    val phone: String? = null,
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
    fun toDomain(): LegalCase = LegalCase(
        id = id,
        title = title,
        caseNumber = caseNumber,
        cnr = cnr,
        court = court,
        clientName = clientName,
        phone = phone,
        nextDate = LocalDate.ofEpochDay(nextDateEpochDay),
        notes = notes,
        isClosed = isClosed,
        closedAtEpochMillis = closedAtEpochMillis,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

    companion object {
        fun fromDomain(
            legalCase: LegalCase,
            createdAtEpochMillis: Long = legalCase.createdAtEpochMillis,
            updatedAtEpochMillis: Long = legalCase.updatedAtEpochMillis,
        ): CaseEntity = CaseEntity(
            id = legalCase.id,
            title = legalCase.title,
            caseNumber = legalCase.caseNumber,
            cnr = legalCase.cnr,
            court = legalCase.court,
            clientName = legalCase.clientName,
            phone = legalCase.phone,
            nextDateEpochDay = legalCase.nextDate.toEpochDay(),
            notes = legalCase.notes,
            isClosed = legalCase.isClosed,
            closedAtEpochMillis = legalCase.closedAtEpochMillis,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }
}
