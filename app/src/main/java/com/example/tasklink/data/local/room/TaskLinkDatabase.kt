package com.example.tasklink.data.local.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        CourseEntity::class,
        SectionEntity::class,
        ScheduleEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class TaskLinkDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    abstract fun academicCatalogDao(): AcademicCatalogDao

    abstract fun scheduleDao(): ScheduleDao

    companion object {

        @Volatile
        private var instance: TaskLinkDatabase? = null

        fun getInstance(context: Context): TaskLinkDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TaskLinkDatabase::class.java,
                    "tasklink.db"
                )
                    .addMigrations(
                        DatabaseMigrations.MIGRATION_1_2,
                        DatabaseMigrations.MIGRATION_2_3
                    )
                    .build()
                    .also {
                        instance = it
                    }
            }
        }
    }
}