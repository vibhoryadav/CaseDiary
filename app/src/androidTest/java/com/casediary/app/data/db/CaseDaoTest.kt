package com.casediary.app.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CaseDaoTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbFile: File = context.getDatabasePath("casediary-test-persistence.db")

    @After
    fun cleanup() {
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
    }

    @Test
    fun insertSortUpdateDeleteAndPersistThreeCasesAcrossDbReopen() = runBlocking {
        dbFile.delete()

        val db1 = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name)
            .addMigrations(CaseDiaryDatabase.MIGRATION_1_2, CaseDiaryDatabase.MIGRATION_2_3, CaseDiaryDatabase.MIGRATION_3_4)
            .build()
        val dao1 = db1.caseDao()

        dao1.insertCase(
            CaseEntity(
                title = "Verma vs. Delhi Jal Board",
                caseNumber = "WP(C)/412/2026",
                cnr = "DLHC010099112026",
                court = "High Court of Delhi",
                clientName = "Sunil Verma",
                phone = "9810011223",
                nextDateEpochDay = LocalDate.of(2027, 2, 4).toEpochDay(),
                notes = "Counter affidavit stage",
                createdAtEpochMillis = 100L,
                updatedAtEpochMillis = 100L,
            ),
        )
        dao1.insertCase(
            CaseEntity(
                title = "Sharma vs. Kapoor",
                caseNumber = "CS/218/2026",
                court = "District Court, Saket",
                clientName = "Rajesh Sharma",
                nextDateEpochDay = LocalDate.of(2027, 1, 5).toEpochDay(),
                notes = "Plaintiff evidence",
                createdAtEpochMillis = 200L,
                updatedAtEpochMillis = 200L,
            ),
        )
        val thirdId = dao1.insertCase(
            CaseEntity(
                title = "State vs. Ajay Singh",
                caseNumber = "CR/104/2026",
                court = "Patiala House Courts",
                clientName = "Ajay Singh",
                nextDateEpochDay = LocalDate.of(2027, 1, 18).toEpochDay(),
                notes = "Bail arguments",
                createdAtEpochMillis = 300L,
                updatedAtEpochMillis = 300L,
            ),
        )
        db1.close()

        val db2 = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name)
            .addMigrations(CaseDiaryDatabase.MIGRATION_1_2, CaseDiaryDatabase.MIGRATION_2_3, CaseDiaryDatabase.MIGRATION_3_4)
            .build()
        val dao2 = db2.caseDao()
        val sorted = dao2.observeCasesSortedByDate().first()

        assertEquals(3, sorted.size)
        assertEquals(
            listOf("Sharma vs. Kapoor", "State vs. Ajay Singh", "Verma vs. Delhi Jal Board"),
            sorted.map { it.title },
        )

        val toEdit = dao2.getCaseById(thirdId)!!
        dao2.updateCase(toEdit.copy(court = "Rouse Avenue Courts", updatedAtEpochMillis = 400L))
        assertEquals("Rouse Avenue Courts", dao2.getCaseById(thirdId)?.court)

        dao2.deleteCaseById(thirdId)
        assertNull(dao2.getCaseById(thirdId))
        assertEquals(2, dao2.observeCasesSortedByDate().first().size)
        db2.close()
    }

    @Test
    fun hearingTransactionsCloseReopenAndForeignKeyCascadeWorkInRealSqlite() = runBlocking {
        dbFile.delete()

        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name)
            .addMigrations(CaseDiaryDatabase.MIGRATION_1_2, CaseDiaryDatabase.MIGRATION_2_3, CaseDiaryDatabase.MIGRATION_3_4)
            .build()
        val dao = db.caseDao()

        val caseId = dao.insertCase(
            CaseEntity(
                title = "Sharma vs. Verma",
                caseNumber = "CS/218/2026",
                court = "Saket",
                clientName = "Rajesh Sharma",
                nextDateEpochDay = LocalDate.of(2027, 2, 15).toEpochDay(),
                createdAtEpochMillis = 100L,
                updatedAtEpochMillis = 100L,
            ),
        )

        assertTrue(
            dao.recordHearingAndUpdateCase(
                caseId = caseId,
                summary = "Issues framed",
                nextDateEpochDay = LocalDate.of(2027, 3, 1).toEpochDay(),
                recordedAtEpochMillis = 200L,
            ),
        )
        assertTrue(dao.closeCaseWithOptionalNote(caseId, "Settled early", 300L))
        assertTrue(dao.getCaseById(caseId)!!.isClosed)

        // Update preserving state must keep closed flag
        val closedEntity = dao.getCaseById(caseId)!!
        assertTrue(dao.updatePreservingState(closedEntity.copy(isClosed = false, notes = "Updated note"), 350L))
        assertTrue(dao.getCaseById(caseId)!!.isClosed)
        assertEquals("Updated note", dao.getCaseById(caseId)!!.notes)

        // Reopen with earlier date and record another hearing; order must follow recorded_at_epoch_millis DESC
        assertTrue(dao.reopenCase(caseId, LocalDate.of(2026, 12, 31).toEpochDay(), 400L))
        assertFalse(dao.getCaseById(caseId)!!.isClosed)
        assertTrue(
            dao.recordHearingAndUpdateCase(
                caseId = caseId,
                summary = "Execution hearing",
                nextDateEpochDay = LocalDate.of(2027, 1, 10).toEpochDay(),
                recordedAtEpochMillis = 500L,
            ),
        )

        val hearings = dao.observeHearingsForCase(caseId).first()
        assertEquals(listOf("Execution hearing", "Settled early", "Issues framed"), hearings.map { it.summary })

        // Deleting parent case must cascade-delete all hearings in SQLite
        dao.deleteCaseById(caseId)
        assertTrue(dao.observeHearingsForCase(caseId).first().isEmpty())

        // Verify deleteAllData wipes cases and hearings persistently across reopen
        val secondId = dao.insertCase(
            CaseEntity(
                title = "Temporary Case",
                caseNumber = "CS/99/2026",
                court = "Saket",
                clientName = "Client",
                nextDateEpochDay = LocalDate.of(2027, 1, 10).toEpochDay(),
                createdAtEpochMillis = 600L,
                updatedAtEpochMillis = 600L,
            ),
        )
        assertTrue(dao.recordHearingAndUpdateCase(secondId, "Note", LocalDate.of(2027, 1, 20).toEpochDay(), 700L))
        dao.deleteAllData()
        db.close()

        val reopened = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name)
            .addMigrations(CaseDiaryDatabase.MIGRATION_1_2, CaseDiaryDatabase.MIGRATION_2_3, CaseDiaryDatabase.MIGRATION_3_4)
            .addCallback(CaseDiaryDatabase.securityCallback)
            .build()
        val secureDeleteMode = reopened.openHelper.writableDatabase
            .query("PRAGMA secure_delete")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                cursor.getInt(0)
            }
        assertTrue("PRAGMA secure_delete must be 1, was $secureDeleteMode", secureDeleteMode == 1)
        assertTrue(reopened.caseDao().observeCasesSortedByDate().first().isEmpty())
        assertTrue(reopened.caseDao().observeHearingsForCase(secondId).first().isEmpty())
        reopened.close()
    }

    @Test
    fun version3TasksUrgentAndExplicitStageTransactionsWorkInRealSqlite() = runBlocking {
        dbFile.delete()
        val db = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name)
            .addMigrations(CaseDiaryDatabase.MIGRATION_1_2, CaseDiaryDatabase.MIGRATION_2_3, CaseDiaryDatabase.MIGRATION_3_4)
            .build()
        val dao = db.caseDao()

        val caseId = dao.insertCase(
            CaseEntity(
                title = "Chambers Matter",
                caseNumber = "WP/50/2027",
                court = "High Court of Delhi",
                courtRoom = "Court 2",
                clientName = "Anil Verma",
                opposingCounsel = "Adv. K. Rao",
                stage = "Admission",
                isUrgent = false,
                nextDateEpochDay = LocalDate.of(2027, 1, 15).toEpochDay(),
                createdAtEpochMillis = 100L,
                updatedAtEpochMillis = 100L,
            ),
        )

        assertTrue(dao.setCaseUrgent(caseId, true, 150L) > 0)
        assertTrue(dao.getCaseById(caseId)!!.isUrgent)

        val taskId = dao.insertTask(
            CaseTaskEntity(
                caseId = caseId,
                title = "File written submissions",
                isCompleted = false,
                createdAtEpochMillis = 200L,
            ),
        )
        assertTrue(dao.setTaskCompleted(taskId, true) > 0)
        assertTrue(dao.observeAllCaseTasks().first().single().isCompleted)

        assertTrue(
            dao.recordHearingAndUpdateCaseWithStage(
                caseId = caseId,
                summary = "Arguments heard",
                nextDateEpochDay = LocalDate.of(2027, 2, 1).toEpochDay(),
                stage = "",
                updateCaseStage = true,
                recordedAtEpochMillis = 300L,
            ),
        )
        assertEquals("", dao.getCaseById(caseId)!!.stage)

        assertTrue(dao.deleteTaskById(taskId) > 0)
        assertTrue(dao.observeTasksForCase(caseId).first().isEmpty())
        db.close()
    }
}
