package com.casediary.app.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

        val db1 = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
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

        val db2 = Room.databaseBuilder(context, CaseDiaryDatabase::class.java, dbFile.name).build()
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
}
