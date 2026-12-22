package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CategoryEntity::class, TaskEntity::class, SubTaskEntity::class],
    version = 2,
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

        @Volatile
        private var INSTANCE: SixtyDatabase? = null

        fun getInstance(context: Context): SixtyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SixtyDatabase::class.java,
                    "sixty_planner.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
