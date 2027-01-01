package com.casediary.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CaseEntity::class,
        HearingEntity::class,
        CaseTaskEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class CaseDiaryDatabase : RoomDatabase() {
    abstract fun caseDao(): CaseDao

    companion object {
        const val DATABASE_NAME = "casediary.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cases ADD COLUMN is_closed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cases ADD COLUMN closed_at_epoch_millis INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hearings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `case_id` INTEGER NOT NULL,
                        `hearing_date` INTEGER NOT NULL,
                        `summary` TEXT NOT NULL,
                        `next_date` INTEGER,
                        `recorded_at_epoch_millis` INTEGER NOT NULL,
                        FOREIGN KEY(`case_id`) REFERENCES `cases`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hearings_case_id` ON `hearings` (`case_id`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cases ADD COLUMN court_room TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cases ADD COLUMN opposing_counsel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cases ADD COLUMN stage TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cases ADD COLUMN is_urgent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE hearings ADD COLUMN stage TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `case_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `case_id` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `is_completed` INTEGER NOT NULL DEFAULT 0,
                        `created_at_epoch_millis` INTEGER NOT NULL,
                        FOREIGN KEY(`case_id`) REFERENCES `cases`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_case_tasks_case_id` ON `case_tasks` (`case_id`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cases ADD COLUMN practice_sector TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cases ADD COLUMN practice_area TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val securityCallback = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.query("PRAGMA secure_delete = ON").use { it.moveToFirst() }
            }
        }

        @Volatile
        private var instance: CaseDiaryDatabase? = null

        fun getInstance(context: Context): CaseDiaryDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CaseDiaryDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(securityCallback)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
