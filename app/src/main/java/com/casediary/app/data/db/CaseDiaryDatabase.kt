package com.casediary.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CaseEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class CaseDiaryDatabase : RoomDatabase() {
    abstract fun caseDao(): CaseDao

    companion object {
        const val DATABASE_NAME = "casediary.db"

        @Volatile
        private var instance: CaseDiaryDatabase? = null

        fun getInstance(context: Context): CaseDiaryDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CaseDiaryDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
        }
    }
}
