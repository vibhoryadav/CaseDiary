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
class Migration1To2Test {

    private val dbName = "migration-1-to-2-test.db"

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
    fun migrate1To2PreservesCasesCreatesHearingsAndEnforcesCascadeOnReopen() = runBlocking {
        val epochDay = LocalDate.of(2026, 12, 30).toEpochDay()

        helper.createDatabase(dbName, 1).apply {
            execSQL(
                """
                INSERT INTO cases (title, case_number, cnr, court, client_name, phone, next_date, notes, created_at_epoch_millis, updated_at_epoch_millis)
                VALUES ('Sharma vs. Verma', 'CS/218/2026', 'DLST010012342026', 'District Court, Saket', 'Rajesh Sharma', '9810012345', $epochDay, 'Bring file', 1000, 1000)
                """.trimIndent(),
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            dbName,
            2,
            true,
            CaseDiaryDatabase.MIGRATION_1_2,
        )
        migratedDb.query("SELECT id, title, is_closed, closed_at_epoch_millis, next_date FROM cases").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Sharma vs. Verma", cursor.getString(1))
            assertFalse(cursor.getInt(2) != 0)
            assertTrue(cursor.isNull(3))
            assertEquals(epochDay, cursor.getLong(4))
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
        assertTrue(
            dao.recordHearingAndUpdateCase(
                caseId = 1L,
                summary = "Adjourned for arguments",
                nextDateEpochDay = epochDay + 7,
                recordedAtEpochMillis = 2000L,
            ),
        )
        assertEquals(1, dao.observeHearingsForCase(1L).first().size)

        dao.deleteCaseById(1L)
        assertTrue(dao.observeHearingsForCase(1L).first().isEmpty())
        roomDb.close()
    }
}
