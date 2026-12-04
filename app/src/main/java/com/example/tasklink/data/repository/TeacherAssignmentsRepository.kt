package com.example.tasklink.data.repository

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

data class TeacherAssignment(
    val assignmentId: Long,
    val courseId: Long,
    val courseName: String,
    val sectionId: Long,
    val grade: String,
    val sectionName: String,
    val schoolYear: Int
)

data class PublishTeacherTaskRequest(
    val assignmentId: Long,
    val title: String,
    val description: String,
    val dueDate: String
)

data class PublishedTeacherTask(
    val id: Long,
    val title: String,
    val description: String,
    val dueDate: String
)

interface TeacherAssignmentsApi {
    @GET("teacher/assignments")
    suspend fun list(): List<TeacherAssignment>

    @GET("teacher/tasks")
    suspend fun listPublishedTasks(@Query("assignmentId") assignmentId: Long): List<PublishedTeacherTask>

    @POST("teacher/tasks")
    suspend fun publish(@Body request: PublishTeacherTaskRequest): PublishedTeacherTask
}

class TeacherAssignmentsRepository(
    private val api: TeacherAssignmentsApi
) {
    suspend fun list(): List<TeacherAssignment> = api.list()
    suspend fun listPublishedTasks(assignmentId: Long): List<PublishedTeacherTask> =
        api.listPublishedTasks(assignmentId)

    suspend fun publish(request: PublishTeacherTaskRequest): PublishedTeacherTask =
        api.publish(request).also { task -> check(task.id > 0) }
}
