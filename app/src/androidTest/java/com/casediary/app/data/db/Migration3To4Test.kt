package com.casediary.app.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.casediary.app.data.repository.OfflineCaseRepository
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.domain.model.PracticeArea
import com.casediary.app.domain.model.PracticeSector
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class Migration3To4Test {

    private val dbName = "migration-3-to-4-test.db"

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
    fun migrate3To4PreservesExistingDataAndSupportsPracticeColumnsAndBatchTasks() = runBlocking {
        val epochDay = LocalDate.of(2027, 1, 1).toEpochDay()

        helper.createDatabase(dbName, 3).apply {
            execSQL(
                """
                INSERT INTO cases (title, case_number, cnr, court, court_room, client_name, opposing_counsel, phone, stage, is_urgent, next_date, notes, is_closed, closed_at_epoch_millis, created_at_epoch_millis, updated_at_epoch_millis)
                VALUES ('Sharma vs. Verma', 'CS/218/2026', 'DLST010012342026', 'District Court, Saket', 'Room 4', 'Rajesh Sharma', 'Adv. Verma', '+919810012345', 'Evidence', 1, $epochDay, 'Bring file', 0, NULL, 1000, 1000)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO hearings (case_id, hearing_date, summary, next_date, stage, recorded_at_epoch_millis)
                VALUES (1, $epochDay, 'Evidence heard in part', ${epochDay + 7}, 'Evidence', 1500)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO case_tasks (case_id, title, is_completed, created_at_epoch_millis)
                VALUES (1, 'Carry certified deed', 1, 1600)
                """.trimIndent(),
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            dbName,
            4,
            true,
            CaseDiaryDatabase.MIGRATION_3_4,
        )
        migratedDb.query("SELECT id, title, practice_sector, practice_area FROM cases").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Sharma vs. Verma", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals("", cursor.getString(3))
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
        val fixedClock = Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC)
        val repository = OfflineCaseRepository(roomDb.caseDao(), fixedClock)

        val migratedCase = repository.getCaseById(1L)!!
        assertNull(migratedCase.resolvedSector)
        assertNull(migratedCase.practiceArea)
        assertEquals(1, repository.observeHearingsForCase(1L).first().size)
        assertEquals(1, repository.observeTasksForCase(1L).first().size)

        val newId = repository.saveCase(
            LegalCase(
                title = "Orion Acquisition",
                caseNumber = "MA-2027-01",
                court = "Delaware Chancery",
                clientName = "Meridian Inc.",
                practiceSector = PracticeSector.BUSINESS_FINANCE_TECH,
                practiceArea = PracticeArea.MERGERS_ACQUISITIONS,
                nextDate = LocalDate.of(2027, 1, 5),
            ),
        )
        val loaded = repository.getCaseById(newId)!!
        assertEquals(PracticeSector.BUSINESS_FINANCE_TECH, loaded.resolvedSector)
        assertEquals(PracticeArea.MERGERS_ACQUISITIONS, loaded.practiceArea)

        // Batch starter task insertion deduplicates case-insensitively and preserves order
        val insertedFirst = repository.addCaseTasksBatch(
            caseId = newId,
            titles = listOf("Due diligence", "Disclosure schedules", "  due diligence "),
        )
        assertEquals(2, insertedFirst)
        val insertedSecond = repository.addCaseTasksBatch(
            caseId = newId,
            titles = listOf("DUE DILIGENCE", "Closing packet"),
        )
        assertEquals(1, insertedSecond)
        assertEquals(3, repository.observeTasksForCase(newId).first().size)

        roomDb.close()
    }
}
