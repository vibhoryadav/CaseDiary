package com.casediary.app.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class Migration2To3Test {

    private val dbName = "migration-2-to-3-test.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        CaseDiaryDatabase::class.java,
    )

    @After
    fun cleanup() {
        val dbFile = ApplicationProvider.getApplicationContext<android.content.Context>().getDatabasePath(dbName)
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
    }

    @Test
    fun migrate2To3PreservesCasesAndHearingsAddsAdvocateFieldsAndCascadeTasks() = runBlocking {
        val epochDay = LocalDate.of(2026, 12, 30).toEpochDay()

        helper.createDatabase(dbName, 2).apply {
            execSQL(
                """
                INSERT INTO cases (title, case_number, cnr, court, client_name, phone, next_date, notes, is_closed, closed_at_epoch_millis, created_at_epoch_millis, updated_at_epoch_millis)
                VALUES ('Sharma vs. Verma', 'CS/218/2026', 'DLST010012342026', 'District Court, Saket', 'Rajesh Sharma', '+919810012345', $epochDay, 'Bring file', 0, NULL, 1000, 1000)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO hearings (case_id, hearing_date, summary, next_date, recorded_at_epoch_millis)
                VALUES (1, $epochDay, 'Notice issued', ${epochDay + 7}, 1500)
                """.trimIndent(),
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            dbName,
            3,
            true,
            CaseDiaryDatabase.MIGRATION_2_3,
        )
        migratedDb.query("SELECT id, title, court_room, opposing_counsel, stage, is_urgent FROM cases").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Sharma vs. Verma", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals("", cursor.getString(3))
            assertEquals("", cursor.getString(4))
            assertFalse(cursor.getInt(5) != 0)
        }
        migratedDb.query("SELECT summary, stage FROM hearings").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Notice issued", cursor.getString(0))
            assertEquals("", cursor.getString(1))
        }
        migratedDb.close()

        val roomDb = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CaseDiaryDatabase::class.java,
            dbName,
        )
            .addMigrations(
                CaseDiaryDatabase.MIGRATION_1_2,
                CaseDiaryDatabase.MIGRATION_2_3,
                CaseDiaryDatabase.MIGRATION_3_4,
            )
            .build()
        val dao = roomDb.caseDao()

        val taskId = dao.insertTask(
            CaseTaskEntity(
                caseId = 1L,
                title = "Prepare written synopsis",
                isCompleted = false,
                createdAtEpochMillis = 2000L,
            ),
        )
        assertTrue(taskId > 0L)
        assertEquals(1, dao.observeTasksForCase(1L).first().size)
        assertTrue(dao.setCaseUrgent(1L, true, 2500L) > 0)
        assertTrue(dao.getCaseById(1L)!!.isUrgent)

        dao.deleteCaseById(1L)
        assertTrue(dao.observeTasksForCase(1L).first().isEmpty())
        assertTrue(dao.observeHearingsForCase(1L).first().isEmpty())
        roomDb.close()
    }
}
