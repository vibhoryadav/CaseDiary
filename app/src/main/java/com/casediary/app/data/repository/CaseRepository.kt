package com.casediary.app.data.repository

import com.casediary.app.data.db.CaseDao
import com.casediary.app.data.db.CaseEntity
import com.casediary.app.data.db.CaseTaskEntity
import com.casediary.app.domain.model.CaseTask
import com.casediary.app.domain.model.HearingRecord
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.TaskProgress
import com.casediary.app.util.InputLimits
import com.casediary.app.util.InputSanitizer
import com.casediary.app.util.PhoneFormatter
import com.casediary.app.util.PhoneParseResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import java.util.Locale

interface CaseRepository {
    fun observeCasesSortedByDate(): Flow<List<LegalCase>>
    fun observeCaseById(caseId: Long): Flow<LegalCase?>
    fun observeHearingsForCase(caseId: Long): Flow<List<HearingRecord>>
    fun observeTasksForCase(caseId: Long): Flow<List<CaseTask>> = flowOf(emptyList())
    fun observeTaskProgressByCase(): Flow<Map<Long, TaskProgress>> = flowOf(emptyMap())
    suspend fun getCaseById(caseId: Long): LegalCase?
    suspend fun getActiveCasesForDate(date: LocalDate): List<LegalCase>
    suspend fun saveCase(legalCase: LegalCase): Long
    suspend fun recordHearingUpdate(caseId: Long, summary: String, nextDate: LocalDate): Boolean =
        recordHearingWithStageInternal(caseId = caseId, summary = summary, nextDate = nextDate, stage = "", updateCaseStage = false)
    suspend fun recordHearingUpdate(
        caseId: Long,
        summary: String,
        nextDate: LocalDate,
        stage: String,
    ): Boolean
    suspend fun recordHearingWithStageInternal(
        caseId: Long,
        summary: String,
        nextDate: LocalDate,
        stage: String,
        updateCaseStage: Boolean,
    ): Boolean = recordHearingUpdate(caseId = caseId, summary = summary, nextDate = nextDate, stage = stage)
    suspend fun setCaseUrgent(caseId: Long, isUrgent: Boolean): Boolean = false
    suspend fun addCaseTask(caseId: Long, title: String): Long = 0L
    suspend fun addCaseTasksBatch(caseId: Long, titles: List<String>): Int = 0
    suspend fun toggleCaseTask(taskId: Long, isCompleted: Boolean): Boolean = false
    suspend fun deleteCaseTask(taskId: Long): Boolean = false
    suspend fun closeCase(caseId: Long, closingNote: String? = null): Boolean
    suspend fun reopenCase(caseId: Long, nextDate: LocalDate): Boolean
    suspend fun deleteCase(caseId: Long): Boolean
    suspend fun deleteAllData()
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

    override fun observeTasksForCase(caseId: Long): Flow<List<CaseTask>> {
        return caseDao.observeTasksForCase(caseId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeTaskProgressByCase(): Flow<Map<Long, TaskProgress>> {
        return caseDao.observeAllCaseTasks().map { tasks ->
            tasks.groupBy { it.caseId }
                .mapValues { (_, list) ->
                    TaskProgress(
                        completedCount = list.count { it.isCompleted },
                        totalCount = list.size,
                    )
                }
        }
    }

    override suspend fun getCaseById(caseId: Long): LegalCase? {
        return caseDao.getCaseById(caseId)?.toDomain()
    }

    override suspend fun getActiveCasesForDate(date: LocalDate): List<LegalCase> {
        return caseDao.getActiveCasesForDate(date.toEpochDay()).map { it.toDomain() }
    }

    override suspend fun saveCase(legalCase: LegalCase): Long {
        val sanitizedTitle = InputSanitizer.sanitizeSingleLine(legalCase.title, InputLimits.TITLE_MAX)
        val sanitizedCaseNumber = InputSanitizer.sanitizeSingleLine(legalCase.caseNumber, InputLimits.CASE_NUMBER_MAX)
        val sanitizedCourt = InputSanitizer.sanitizeSingleLine(legalCase.court, InputLimits.COURT_MAX)
        val sanitizedCourtRoom = InputSanitizer.sanitizeSingleLine(legalCase.courtRoom, InputLimits.COURT_ROOM_MAX)
        val sanitizedClientName = InputSanitizer.sanitizeSingleLine(legalCase.clientName, InputLimits.CLIENT_NAME_MAX)
        val sanitizedOpposingCounsel = InputSanitizer.sanitizeSingleLine(legalCase.opposingCounsel, InputLimits.OPPOSING_COUNSEL_MAX)
        val sanitizedStage = InputSanitizer.sanitizeSingleLine(legalCase.stage, InputLimits.STAGE_MAX)
        val sanitizedCnr = legalCase.cnr
            ?.let { InputSanitizer.sanitizeSingleLine(it, InputLimits.CNR_MAX) }
            ?.ifEmpty { null }
        val sanitizedPhone = when (val phoneResult = PhoneFormatter.normalize(legalCase.phone)) {
            PhoneParseResult.Empty -> null
            is PhoneParseResult.Valid -> phoneResult.normalized
            PhoneParseResult.Invalid -> throw IllegalArgumentException("Invalid phone number format")
        }
        val sanitizedNotes = InputSanitizer.sanitizeMultiline(legalCase.notes, InputLimits.NOTES_MAX)

        require(sanitizedTitle.isNotEmpty()) { "Case title cannot be blank" }
        require(sanitizedCourt.isNotEmpty()) { "Court name cannot be blank" }

        val sanitizedCase = legalCase.copy(
            title = sanitizedTitle,
            caseNumber = sanitizedCaseNumber,
            cnr = sanitizedCnr,
            court = sanitizedCourt,
            courtRoom = sanitizedCourtRoom,
            clientName = sanitizedClientName,
            opposingCounsel = sanitizedOpposingCounsel,
            phone = sanitizedPhone,
            stage = sanitizedStage,
            notes = sanitizedNotes,
        )

        val nowMillis = clock.millis()
        return if (sanitizedCase.id == 0L) {
            val entity = CaseEntity.fromDomain(
                legalCase = sanitizedCase,
                createdAtEpochMillis = nowMillis,
                updatedAtEpochMillis = nowMillis,
            )
            caseDao.insertCase(entity)
        } else {
            val entity = CaseEntity.fromDomain(
                legalCase = sanitizedCase,
                createdAtEpochMillis = sanitizedCase.createdAtEpochMillis,
                updatedAtEpochMillis = nowMillis,
            )
            val updated = caseDao.updatePreservingState(
                entity = entity,
                updatedAtEpochMillis = nowMillis,
            )
            if (!updated) {
                throw IllegalStateException("Case ${sanitizedCase.id} no longer exists")
            }
            sanitizedCase.id
        }
    }

    override suspend fun recordHearingUpdate(
        caseId: Long,
        summary: String,
        nextDate: LocalDate,
        stage: String,
    ): Boolean = recordHearingWithStageInternal(
        caseId = caseId,
        summary = summary,
        nextDate = nextDate,
        stage = stage,
        updateCaseStage = true,
    )

    override suspend fun recordHearingWithStageInternal(
        caseId: Long,
        summary: String,
        nextDate: LocalDate,
        stage: String,
        updateCaseStage: Boolean,
    ): Boolean {
        val sanitizedSummary = InputSanitizer.sanitizeMultiline(summary, InputLimits.HEARING_SUMMARY_MAX)
        val sanitizedStage = InputSanitizer.sanitizeSingleLine(stage, InputLimits.STAGE_MAX)
        require(sanitizedSummary.isNotEmpty()) { "Hearing summary cannot be blank" }
        return caseDao.recordHearingAndUpdateCaseWithStage(
            caseId = caseId,
            summary = sanitizedSummary,
            nextDateEpochDay = nextDate.toEpochDay(),
            stage = sanitizedStage,
            updateCaseStage = updateCaseStage,
            recordedAtEpochMillis = clock.millis(),
        )
    }

    override suspend fun setCaseUrgent(caseId: Long, isUrgent: Boolean): Boolean {
        return caseDao.setCaseUrgent(
            caseId = caseId,
            isUrgent = isUrgent,
            updatedAtEpochMillis = clock.millis(),
        ) > 0
    }

    override suspend fun addCaseTask(caseId: Long, title: String): Long {
        val sanitizedTitle = InputSanitizer.sanitizeSingleLine(title, InputLimits.TASK_TITLE_MAX)
        require(sanitizedTitle.isNotEmpty()) { "Task title cannot be blank" }
        caseDao.getCaseById(caseId)
            ?: throw IllegalStateException("Case $caseId does not exist")
        return caseDao.insertTask(
            CaseTaskEntity(
                caseId = caseId,
                title = sanitizedTitle,
                isCompleted = false,
                createdAtEpochMillis = clock.millis(),
            ),
        )
    }

    override suspend fun addCaseTasksBatch(caseId: Long, titles: List<String>): Int {
        val cleanTitles = titles
            .map { InputSanitizer.sanitizeSingleLine(it, InputLimits.TASK_TITLE_MAX) }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
        if (cleanTitles.isEmpty()) return 0
        val inserted = caseDao.insertMissingTasksForCase(
            caseId = caseId,
            cleanTitles = cleanTitles,
            createdAtEpochMillis = clock.millis(),
        )
        if (inserted < 0) {
            throw IllegalStateException("Case $caseId does not exist")
        }
        return inserted
    }

    override suspend fun toggleCaseTask(taskId: Long, isCompleted: Boolean): Boolean {
        return caseDao.setTaskCompleted(taskId = taskId, completed = isCompleted) > 0
    }

    override suspend fun deleteCaseTask(taskId: Long): Boolean {
        return caseDao.deleteTaskById(taskId) > 0
    }

    override suspend fun closeCase(caseId: Long, closingNote: String?): Boolean {
        val sanitizedNote = closingNote
            ?.let { InputSanitizer.sanitizeMultiline(it, InputLimits.CLOSING_NOTE_MAX) }
            ?.ifEmpty { null }
        return caseDao.closeCaseWithOptionalNote(
            caseId = caseId,
            closingNote = sanitizedNote,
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

    override suspend fun deleteAllData() {
        caseDao.deleteAllData()
    }
}
