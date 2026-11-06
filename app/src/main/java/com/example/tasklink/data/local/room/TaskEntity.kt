package com.example.tasklink.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val dueDate: String
)

//la fecha se guarda como año-mes-dia