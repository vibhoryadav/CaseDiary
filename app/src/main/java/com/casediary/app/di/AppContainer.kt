package com.casediary.app.di

import android.content.Context
import com.casediary.app.data.db.CaseDiaryDatabase
import com.casediary.app.data.repository.CaseRepository
import com.casediary.app.data.repository.OfflineCaseRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

private class DynamicSystemZoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}

open class AppContainer(
    context: Context,
    val clock: Clock = DynamicSystemZoneClock(),
    private val customCaseRepository: CaseRepository? = null,
) {
    open val database: CaseDiaryDatabase by lazy {
        CaseDiaryDatabase.getInstance(context)
    }

    open val caseRepository: CaseRepository by lazy {
        customCaseRepository ?: OfflineCaseRepository(
            caseDao = database.caseDao(),
            clock = clock,
        )
    }
}
