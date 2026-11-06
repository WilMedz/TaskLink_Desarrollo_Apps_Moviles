package com.example.tasklink.data.repository

import com.example.tasklink.data.local.room.TaskDao
import com.example.tasklink.data.local.room.TaskEntity
import com.example.tasklink.data.model.AcademicTask
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocalTaskRepository(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun observeTasks(): Flow<List<AcademicTask>> {
        return taskDao.observeTasks().map { entities ->
            entities.map { entity ->
                AcademicTask(
                    id = entity.id,
                    title = entity.title,
                    dueDate = LocalDate.parse(entity.dueDate)
                )
            }
        }
    }

    override suspend fun addTask(task: AcademicTask) {
        require(task.title.isNotBlank()) {
            "El título es obligatorio."
        }

        require(task.title.length <= 120) {
            "El título admite máximo 120 caracteres."
        }

        taskDao.insert(
            TaskEntity(
                id = task.id,
                title = task.title.trim(),
                dueDate = task.dueDate.toString()
            )
        )
    }
}

//esta implementacion local recibe el DAO por constructor, la pantalla no accede directamente a Room