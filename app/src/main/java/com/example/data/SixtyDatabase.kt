package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CategoryEntity::class, TaskEntity::class, SubTaskEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SixtyDatabase : RoomDatabase() {
    abstract fun sixtyDao(): SixtyDao

    companion object {
        @Volatile
        private var INSTANCE: SixtyDatabase? = null

        fun getInstance(context: Context): SixtyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SixtyDatabase::class.java,
                    "sixty_planner.db"
                )
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
