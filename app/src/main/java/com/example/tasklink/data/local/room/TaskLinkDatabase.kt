package com.example.tasklink.data.local.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TaskEntity::class],
    version = 1,
    exportSchema = true
)
abstract class TaskLinkDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {

        @Volatile
        private var instance: TaskLinkDatabase? = null

        fun getInstance(context: Context): TaskLinkDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TaskLinkDatabase::class.java,
                    "tasklink.db"
                ).build().also {
                    instance = it
                }
            }
        }
    }
}