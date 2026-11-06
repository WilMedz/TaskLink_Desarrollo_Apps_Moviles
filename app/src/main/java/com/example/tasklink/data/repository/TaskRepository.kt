package com.example.tasklink.data.repository

import com.example.tasklink.data.model.AcademicTask
import kotlinx.coroutines.flow.Flow

interface TaskRepository {

    fun observeTasks(): Flow<List<AcademicTask>>

    suspend fun addTask(task: AcademicTask)
}