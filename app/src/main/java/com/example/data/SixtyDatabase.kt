package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        TaskEntity::class,
        SubTaskEntity::class,
        JournalEntryEntity::class,
        PendingCalendarDeletionEntity::class,
        ExternalCalendarEventEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class SixtyDatabase : RoomDatabase() {
    abstract fun sixtyDao(): SixtyDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN color_hex TEXT")
                db.execSQL("ALTER TABLE categories ADD COLUMN icon_name TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence TEXT NOT NULL DEFAULT 'none'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_entries` (
                        `date_key` TEXT NOT NULL,
                        `item_one` TEXT NOT NULL,
                        `item_two` TEXT NOT NULL,
                        `updated_at` TEXT NOT NULL,
                        PRIMARY KEY(`date_key`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE journal_entries ADD COLUMN mood TEXT")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence_end_date TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence_anchor_day INTEGER")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN google_calendar_event_id TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN gcal_sync_state TEXT NOT NULL DEFAULT 'none'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `gcal_pending_deletions` (
                        `event_id` TEXT NOT NULL,
                        `created_at` TEXT NOT NULL,
                        PRIMARY KEY(`event_id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN duration_minutes INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE tasks ADD COLUMN preferred_window TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN parsed_time_dismissed INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `external_calendar_events` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT,
                        `date_key` TEXT NOT NULL,
                        `start_time` TEXT,
                        `end_time` TEXT,
                        `is_all_day` INTEGER NOT NULL DEFAULT 0,
                        `html_link` TEXT,
                        `calendar_email` TEXT,
                        `updated_at` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_external_calendar_events_date_key` ON `external_calendar_events` (`date_key`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: SixtyDatabase? = null

        fun getInstance(context: Context): SixtyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SixtyDatabase::class.java,
                    "sixty_planner.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
