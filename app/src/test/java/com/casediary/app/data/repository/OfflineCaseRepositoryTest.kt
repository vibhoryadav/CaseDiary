package com.casediary.app.data.repository

import com.casediary.app.data.db.CaseDao
import com.casediary.app.data.db.CaseEntity
import com.casediary.app.domain.model.LegalCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class FakeCaseDao : CaseDao {
    private val rows = MutableStateFlow<List<CaseEntity>>(emptyList())
    private var nextId = 1L
    var failOnRead: Boolean = false
    var failOnSave: Boolean = false
    var failOnDelete: Boolean = false
    var insertCalls: Int = 0

    override fun observeCasesSortedByDate(): Flow<List<CaseEntity>> =
        rows.map { list ->
            if (failOnRead) throw IllegalStateException("Simulated read error")
            list.sortedWith(compareBy<CaseEntity> { it.nextDateEpochDay }.thenBy { it.id })
        }

    override fun observeCaseById(caseId: Long): Flow<CaseEntity?> =
        rows.map { list ->
            if (failOnRead) throw IllegalStateException("Simulated read error")
            list.firstOrNull { it.id == caseId }
        }

    override suspend fun getCaseById(caseId: Long): CaseEntity? {
        if (failOnRead) throw IllegalStateException("Simulated read error")
        return rows.value.firstOrNull { it.id == caseId }
    }

    override suspend fun insertCase(entity: CaseEntity): Long {
        if (failOnSave) throw IllegalStateException("Simulated insert error")
        insertCalls++
        val assignedId = if (entity.id == 0L) nextId++ else entity.id
        val saved = entity.copy(id = assignedId)
        rows.value = rows.value + saved
        return assignedId
    }

    override suspend fun updateCase(entity: CaseEntity): Int {
        if (failOnSave) throw IllegalStateException("Simulated update error")
        val index = rows.value.indexOfFirst { it.id == entity.id }
        if (index < 0) return 0
        val mutable = rows.value.toMutableList()
        mutable[index] = entity
        rows.value = mutable
        return 1
    }

    override suspend fun deleteCaseById(caseId: Long): Int {
        if (failOnDelete) throw IllegalStateException("Simulated delete error")
        val before = rows.value.size
        rows.value = rows.value.filterNot { it.id == caseId }
        return if (rows.value.size < before) 1 else 0
    }
}

private class MutableTestClock(private var currentMillis: Long) : Clock() {
    override fun getZone() = ZoneOffset.UTC
    override fun withZone(zone: java.time.ZoneId?) = this
    override fun instant(): Instant = Instant.ofEpochMilli(currentMillis)
    fun advanceBy(millis: Long) {
        currentMillis += millis
    }
}

class OfflineCaseRepositoryTest {

    @Test
    fun saveAndObserveCasesSortedByDateWithTieBreakAndPreserveCreatedTimestampOnEdit() = runTest {
        val clock = MutableTestClock(1_000_000L)
        val repository = OfflineCaseRepository(FakeCaseDao(), clock)

        val laterId = repository.saveCase(
            LegalCase(
                title = "Verma vs. State",
                caseNumber = "CR/102/2026",
                court = "Patiala House Courts",
                clientName = "Sunil Verma",
                nextDate = LocalDate.of(2027, 2, 10),
            ),
        )
        val earlierFirstId = repository.saveCase(
            LegalCase(
                title = "Sharma vs. Kapoor",
                caseNumber = "CS/55/2026",
                cnr = "DLST010001232026",
                court = "District Court, Saket",
                clientName = "Rajesh Sharma",
                phone = "9810011223",
                nextDate = LocalDate.of(2027, 1, 15),
                notes = "File replication",
            ),
        )
        val earlierSecondId = repository.saveCase(
            LegalCase(
                title = "Rao vs. Gupta",
                caseNumber = "CS/56/2026",
                court = "District Court, Saket",
                clientName = "Kiran Rao",
                nextDate = LocalDate.of(2027, 1, 15),
            ),
        )

        val sorted = repository.observeCasesSortedByDate().first()
        assertEquals(listOf(earlierFirstId, earlierSecondId, laterId), sorted.map { it.id })

        clock.advanceBy(5_000L)
        val existing = repository.getCaseById(earlierFirstId)!!
        repository.saveCase(existing.copy(court = "High Court of Delhi"))

        val updated = repository.getCaseById(earlierFirstId)!!
        assertEquals("High Court of Delhi", updated.court)
        assertEquals(1_000_000L, updated.createdAtEpochMillis)
        assertEquals(1_005_000L, updated.updatedAtEpochMillis)
    }

    @Test(expected = IllegalStateException::class)
    fun saveCaseThrowsWhenUpdatingMissingCase() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), Clock.fixed(Instant.ofEpochMilli(1_000L), ZoneOffset.UTC))
        repository.saveCase(
            LegalCase(
                id = 999L,
                title = "Missing Case",
                caseNumber = "CS/999/2026",
                court = "Saket",
                clientName = "Nobody",
                nextDate = LocalDate.of(2027, 1, 15),
            ),
        )
    }

    @Test
    fun deleteRemovesCaseAndReturnsAccurateBoolean() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), Clock.fixed(Instant.ofEpochMilli(1_000L), ZoneOffset.UTC))
        val id = repository.saveCase(
            LegalCase(
                title = "Mehta vs. Rao",
                caseNumber = "CS/88/2026",
                court = "Tis Hazari Court",
                clientName = "Anita Mehta",
                nextDate = LocalDate.of(2027, 1, 20),
            ),
        )

        assertTrue(repository.deleteCase(id))
        assertFalse(repository.deleteCase(id))
        assertNull(repository.getCaseById(id))
    }
}
