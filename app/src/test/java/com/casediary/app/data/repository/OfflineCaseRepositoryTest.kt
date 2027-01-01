package com.casediary.app.data.repository

import com.casediary.app.data.db.CaseDao
import com.casediary.app.data.db.CaseEntity
import com.casediary.app.data.db.CaseTaskEntity
import com.casediary.app.data.db.HearingEntity
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
import com.casediary.app.domain.model.TaskProgress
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
    private val hearings = MutableStateFlow<List<HearingEntity>>(emptyList())
    private val tasks = MutableStateFlow<List<CaseTaskEntity>>(emptyList())
    private var nextId = 1L
    private var nextHearingId = 1L
    private var nextTaskId = 1L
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

    override suspend fun getActiveCasesForDate(epochDay: Long): List<CaseEntity> {
        if (failOnRead) throw IllegalStateException("Simulated read error")
        return rows.value
            .filter { !it.isClosed && it.nextDateEpochDay == epochDay }
            .sortedWith(compareBy<CaseEntity> { it.nextDateEpochDay }.thenBy { it.id })
    }

    override fun observeHearingsForCase(caseId: Long): Flow<List<HearingEntity>> =
        hearings.map { list ->
            if (failOnRead) throw IllegalStateException("Simulated hearing read error")
            list.filter { it.caseId == caseId }
                .sortedWith(compareByDescending<HearingEntity> { it.recordedAtEpochMillis }.thenByDescending { it.id })
        }

    override fun observeTasksForCase(caseId: Long): Flow<List<CaseTaskEntity>> =
        tasks.map { list ->
            if (failOnRead) throw IllegalStateException("Simulated task read error")
            list.filter { it.caseId == caseId }
                .sortedWith(
                    compareBy<CaseTaskEntity> { it.isCompleted }
                        .thenBy { it.createdAtEpochMillis }
                        .thenBy { it.id },
                )
        }

    override fun observeAllCaseTasks(): Flow<List<CaseTaskEntity>> =
        tasks.map { list ->
            if (failOnRead) throw IllegalStateException("Simulated task read error")
            list
        }

    override suspend fun getTaskTitlesForCase(caseId: Long): List<String> {
        if (failOnRead) throw IllegalStateException("Simulated task read error")
        return tasks.value.filter { it.caseId == caseId }.map { it.title }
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

    override suspend fun insertHearing(entity: HearingEntity): Long {
        if (failOnSave) throw IllegalStateException("Simulated hearing insert error")
        val assignedId = if (entity.id == 0L) nextHearingId++ else entity.id
        val saved = entity.copy(id = assignedId)
        hearings.value = hearings.value + saved
        return assignedId
    }

    override suspend fun insertTask(entity: CaseTaskEntity): Long {
        if (failOnSave) throw IllegalStateException("Simulated task insert error")
        val assignedId = if (entity.id == 0L) nextTaskId++ else entity.id
        val saved = entity.copy(id = assignedId)
        tasks.value = tasks.value + saved
        return assignedId
    }

    override suspend fun insertTasks(entities: List<CaseTaskEntity>): List<Long> {
        if (failOnSave) throw IllegalStateException("Simulated task insert error")
        return entities.map { insertTask(it) }
    }

    override suspend fun setTaskCompleted(taskId: Long, completed: Boolean): Int {
        if (failOnSave) throw IllegalStateException("Simulated task update error")
        val index = tasks.value.indexOfFirst { it.id == taskId }
        if (index < 0) return 0
        val mutable = tasks.value.toMutableList()
        mutable[index] = mutable[index].copy(isCompleted = completed)
        tasks.value = mutable
        return 1
    }

    override suspend fun deleteTaskById(taskId: Long): Int {
        if (failOnDelete) throw IllegalStateException("Simulated task delete error")
        val before = tasks.value.size
        tasks.value = tasks.value.filterNot { it.id == taskId }
        return if (tasks.value.size < before) 1 else 0
    }

    override suspend fun setCaseUrgent(caseId: Long, isUrgent: Boolean, updatedAtEpochMillis: Long): Int {
        if (failOnSave) throw IllegalStateException("Simulated urgent toggle error")
        val index = rows.value.indexOfFirst { it.id == caseId }
        if (index < 0) return 0
        val mutable = rows.value.toMutableList()
        mutable[index] = mutable[index].copy(isUrgent = isUrgent, updatedAtEpochMillis = updatedAtEpochMillis)
        rows.value = mutable
        return 1
    }

    override suspend fun deleteCaseById(caseId: Long): Int {
        if (failOnDelete) throw IllegalStateException("Simulated delete error")
        val before = rows.value.size
        rows.value = rows.value.filterNot { it.id == caseId }
        hearings.value = hearings.value.filterNot { it.caseId == caseId }
        tasks.value = tasks.value.filterNot { it.caseId == caseId }
        return if (rows.value.size < before) 1 else 0
    }

    override suspend fun deleteAllTasks(): Int {
        if (failOnDelete) throw IllegalStateException("Simulated delete error")
        val count = tasks.value.size
        tasks.value = emptyList()
        return count
    }

    override suspend fun deleteAllHearings(): Int {
        if (failOnDelete) throw IllegalStateException("Simulated delete error")
        val count = hearings.value.size
        hearings.value = emptyList()
        return count
    }

    override suspend fun deleteAllCases(): Int {
        if (failOnDelete) throw IllegalStateException("Simulated delete error")
        val count = rows.value.size
        rows.value = emptyList()
        return count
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

    @Test(expected = IllegalArgumentException::class)
    fun recordHearingRejectsBlankSummary() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), Clock.fixed(Instant.ofEpochMilli(1_000L), ZoneOffset.UTC))
        val id = repository.saveCase(
            LegalCase(
                title = "Test Case",
                caseNumber = "CS/1/2026",
                court = "Saket",
                clientName = "Client",
                nextDate = LocalDate.of(2026, 12, 30),
            ),
        )
        repository.recordHearingUpdate(id, "   ", LocalDate.of(2027, 1, 5))
    }

    @Test
    fun recordHearingMovesOldDatesToHistoryAndCloseEarlyReopenKeepsEventOrder() = runTest {
        val clock = MutableTestClock(1_000L)
        val repository = OfflineCaseRepository(FakeCaseDao(), clock)

        val caseId = repository.saveCase(
            LegalCase(
                title = "Sharma vs. Verma",
                caseNumber = "CS/218/2026",
                court = "District Court, Saket",
                clientName = "Rajesh Sharma",
                nextDate = LocalDate.of(2027, 2, 15),
            ),
        )

        // Close early while scheduled date is far in the future, with blank note -> fallback label
        clock.advanceBy(1_000L)
        assertTrue(repository.closeCase(caseId, "   "))
        assertFalse(repository.closeCase(caseId, "Already closed"))
        val closedCase = repository.getCaseById(caseId)!!
        assertTrue(closedCase.isClosed)
        assertEquals(2_000L, closedCase.closedAtEpochMillis)

        // Recording hearing on a closed case fails safely
        assertFalse(repository.recordHearingUpdate(caseId, "Should fail", LocalDate.of(2027, 2, 1)))

        // Editing closed case preserves closed status
        repository.saveCase(closedCase.copy(notes = "Decree copy received", isClosed = false))
        assertTrue(repository.getCaseById(caseId)!!.isClosed)

        // Reopen with earlier date (preponed / tomorrow) and record a newer hearing
        clock.advanceBy(1_000L)
        assertTrue(repository.reopenCase(caseId, LocalDate.of(2026, 12, 31)))
        assertFalse(repository.reopenCase(caseId, LocalDate.of(2027, 1, 1)))

        clock.advanceBy(1_000L)
        assertTrue(
            repository.recordHearingUpdate(
                caseId = caseId,
                summary = "Fresh application heard",
                nextDate = LocalDate.of(2027, 1, 10),
            ),
        )

        val history = repository.observeHearingsForCase(caseId).first()
        assertEquals(2, history.size)
        // Most recently recorded event must appear first even though hearingDate 2026-12-31 < 2027-02-15
        assertEquals("Fresh application heard", history[0].summary)
        assertEquals(LocalDate.of(2026, 12, 31), history[0].hearingDate)
        assertEquals(LocalDate.of(2027, 1, 10), history[0].nextDate)
        assertEquals("Case marked closed", history[1].summary)
        assertEquals(LocalDate.of(2027, 2, 15), history[1].hearingDate)
        assertNull(history[1].nextDate)

        // Deleting case clears its history too
        assertTrue(repository.deleteCase(caseId))
        assertTrue(repository.observeHearingsForCase(caseId).first().isEmpty())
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

    @Test
    fun repositorySanitizesExtremeInputsNormalizesPhoneAndDeletesAllData() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), Clock.fixed(Instant.ofEpochMilli(1_000L), ZoneOffset.UTC))
        val id = repository.saveCase(
            LegalCase(
                title = "  '; DROP TABLE cases; -- " + "x".repeat(500),
                caseNumber = "CS/99/2026\u0000",
                court = "High Court\nBench",
                clientName = "  Rajesh\tSharma  ",
                phone = "098100 12345",
                nextDate = LocalDate.of(2027, 1, 20),
                notes = "N".repeat(4000),
            ),
        )

        val saved = repository.getCaseById(id)!!
        assertEquals(com.casediary.app.util.InputLimits.TITLE_MAX, saved.title.length)
        assertEquals("CS/99/2026", saved.caseNumber)
        assertEquals("High Court Bench", saved.court)
        assertEquals("+919810012345", saved.phone)
        assertEquals(com.casediary.app.util.InputLimits.NOTES_MAX, saved.notes.length)

        repository.recordHearingUpdate(id, "Adjourned", LocalDate.of(2027, 2, 1))
        repository.deleteAllData()
        assertTrue(repository.observeCasesSortedByDate().first().isEmpty())
        assertTrue(repository.observeHearingsForCase(id).first().isEmpty())
    }

    @Test
    fun getActiveCasesForDateFiltersClosedAndOtherDates() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), Clock.fixed(Instant.ofEpochMilli(1_000L), ZoneOffset.UTC))
        val targetDate = LocalDate.of(2026, 12, 31)

        val activeId1 = repository.saveCase(
            LegalCase(
                title = "Alpha vs. Beta",
                caseNumber = "CS/1/2026",
                court = "Saket",
                clientName = "A. Verma",
                nextDate = targetDate,
            ),
        )
        val closedId = repository.saveCase(
            LegalCase(
                title = "Closed Matter",
                caseNumber = "CS/2/2026",
                court = "Saket",
                clientName = "B. Singh",
                nextDate = targetDate,
            ),
        )
        repository.closeCase(closedId, "Disposed")
        repository.saveCase(
            LegalCase(
                title = "Other Date Matter",
                caseNumber = "CS/3/2026",
                court = "Rohini",
                clientName = "C. Rao",
                nextDate = targetDate.plusDays(1),
            ),
        )
        val activeId2 = repository.saveCase(
            LegalCase(
                title = "Gamma vs. Delta",
                caseNumber = "CS/4/2026",
                court = "Tis Hazari",
                clientName = "D. Mehta",
                nextDate = targetDate,
            ),
        )

        val results = repository.getActiveCasesForDate(targetDate)
        assertEquals(listOf(activeId1, activeId2), results.map { it.id })
    }

    @Test
    fun repositoryAllowsOptionalEmptyCaseNumberAndClientNameWhenTitleAndCourtPresent() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), Clock.fixed(Instant.ofEpochMilli(1_000L), ZoneOffset.UTC))
        val id = repository.saveCase(
            LegalCase(
                title = "Urgent Mentioning",
                caseNumber = "   ",
                court = "High Court of Delhi",
                clientName = "",
                nextDate = LocalDate.of(2027, 1, 2),
            ),
        )

        val saved = repository.getCaseById(id)!!
        assertEquals("Urgent Mentioning", saved.title)
        assertEquals("", saved.caseNumber)
        assertEquals("High Court of Delhi", saved.court)
        assertEquals("", saved.clientName)
    }

    @Test
    fun chamberFieldsUrgentFlagHearingStageAndPrepTasksWorkEndToEnd() = runTest {
        val clock = MutableTestClock(5_000L)
        val repository = OfflineCaseRepository(FakeCaseDao(), clock)

        val caseId = repository.saveCase(
            LegalCase(
                title = "Khanna vs. Municipal Corp",
                caseNumber = "WP(C)/800/2026",
                court = "High Court of Delhi",
                courtRoom = "  Court No. 12\tBench A ",
                clientName = "Meera Khanna",
                opposingCounsel = "Adv. R. K. Joshi",
                stage = "Admission",
                isUrgent = true,
                nextDate = LocalDate.of(2027, 1, 10),
            ),
        )

        val saved = repository.getCaseById(caseId)!!
        assertEquals("Court No. 12 Bench A", saved.courtRoom)
        assertEquals("Adv. R. K. Joshi", saved.opposingCounsel)
        assertEquals("Admission", saved.stage)
        assertTrue(saved.isUrgent)

        val t1 = repository.addCaseTask(caseId, "File certified copy")
        val t2 = repository.addCaseTask(caseId, "Serve advance notice")
        assertTrue(repository.toggleCaseTask(t1, true))
        val progress = repository.observeTaskProgressByCase().first()[caseId]
        assertEquals(TaskProgress(completedCount = 1, totalCount = 2), progress)
        assertTrue(repository.deleteCaseTask(t2))
        assertEquals(1, repository.observeTasksForCase(caseId).first().size)

        assertTrue(repository.setCaseUrgent(caseId, false))
        assertFalse(repository.getCaseById(caseId)!!.isUrgent)

        clock.advanceBy(1_000L)
        assertTrue(
            repository.recordHearingUpdate(
                caseId = caseId,
                summary = "Notice issued to respondents",
                nextDate = LocalDate.of(2027, 2, 1),
                stage = "Arguments",
            ),
        )
        val afterHearing = repository.getCaseById(caseId)!!
        assertEquals("Arguments", afterHearing.stage)
        assertEquals("Arguments", repository.observeHearingsForCase(caseId).first().single().stage)

        // 3-arg legacy update preserves current stage
        clock.advanceBy(1_000L)
        assertTrue(repository.recordHearingUpdate(caseId, "Preserving stage", LocalDate.of(2027, 2, 10)))
        assertEquals("Arguments", repository.getCaseById(caseId)!!.stage)

        // 4-arg update with empty stage clears stage explicitly
        clock.advanceBy(1_000L)
        assertTrue(repository.recordHearingUpdate(caseId, "Clearing stage", LocalDate.of(2027, 2, 20), stage = ""))
        assertEquals("", repository.getCaseById(caseId)!!.stage)

        repository.deleteAllData()
        assertTrue(repository.observeTasksForCase(caseId).first().isEmpty())
        assertTrue(repository.observeTaskProgressByCase().first().isEmpty())
    }

    @Test
    fun practiceSectorAreaAndBatchStarterTasksPersistWithoutDuplicates() = runTest {
        val repository = OfflineCaseRepository(FakeCaseDao(), MutableTestClock(1_000L))
        val id = repository.saveCase(
            LegalCase(
                title = "Series B Financing",
                caseNumber = "SEC-2027-02",
                court = "SEC / Delaware",
                clientName = "Venture Fund LP",
                practiceSector = PracticeSector.BUSINESS_FINANCE_TECH,
                practiceArea = PracticeArea.SECURITIES_CAPITAL_MARKETS,
                nextDate = LocalDate.of(2027, 2, 14),
            ),
        )

        val loaded = repository.getCaseById(id)!!
        assertEquals(PracticeSector.BUSINESS_FINANCE_TECH, loaded.resolvedSector)
        assertEquals(PracticeArea.SECURITIES_CAPITAL_MARKETS, loaded.practiceArea)

        val addedFirst = repository.addCaseTasksBatch(
            caseId = id,
            titles = listOf("Cap table check", "   ", "Form D filing", "cap table check"),
        )
        assertEquals(2, addedFirst)

        val addedSecond = repository.addCaseTasksBatch(
            caseId = id,
            titles = listOf("CAP TABLE CHECK", "Investor questionnaires"),
        )
        assertEquals(1, addedSecond)
        assertEquals(3, repository.observeTasksForCase(id).first().size)
    }
}
