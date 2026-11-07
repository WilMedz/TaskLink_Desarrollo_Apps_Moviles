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
                    dueDate = LocalDate.parse(entity.dueDate),
                    courseId = entity.courseId,
                    sectionId = entity.sectionId
                )
            }
        }
    }

    override suspend fun addTask(task: AcademicTask) {
        val cleanTitle = task.title.trim()

        require(cleanTitle.isNotBlank()) {
            "El título es obligatorio."
        }

        require(cleanTitle.length <= 120) {
            "El título admite máximo 120 caracteres."
        }

        taskDao.insert(
            TaskEntity(
                id = task.id,
                title = cleanTitle,
                dueDate = task.dueDate.toString(),
                courseId = task.courseId,
                sectionId = task.sectionId
            )
        )
    }

    override suspend fun updateTask(task: AcademicTask) {
        val cleanTitle = task.title.trim()

        require(cleanTitle.isNotBlank()) {
            "El título es obligatorio."
        }

        require(cleanTitle.length <= 120) {
            "El título admite máximo 120 caracteres."
        }

        val affectedRows = taskDao.update(
            TaskEntity(
                id = task.id,
                title = cleanTitle,
                dueDate = task.dueDate.toString(),
                courseId = task.courseId,
                sectionId = task.sectionId
            )
        )

        check(affectedRows == 1) {
            "La tarea ya no está disponible."
        }
    }

    override suspend fun deleteTask(taskId: String) {
        require(taskId.isNotBlank()) {
            "El identificador es obligatorio."
        }

        val affectedRows = taskDao.deleteById(taskId)

        check(affectedRows == 1) {
            "La tarea ya no está disponible."
        }
    }
}