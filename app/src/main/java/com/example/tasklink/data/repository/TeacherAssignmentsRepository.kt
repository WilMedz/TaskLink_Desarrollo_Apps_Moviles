package com.example.tasklink.data.repository

import retrofit2.http.GET
import retrofit2.http.Body
import retrofit2.http.POST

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

data class PublishedTeacherTask(val id: Long)
interface TeacherAssignmentsApi {
    @GET("teacher/assignments")
    suspend fun list(): List<TeacherAssignment>
    @POST("teacher/tasks")
    suspend fun publish(@Body request: PublishTeacherTaskRequest): PublishedTeacherTask
}

class TeacherAssignmentsRepository(
    private val api: TeacherAssignmentsApi
) {
    suspend fun list(): List<TeacherAssignment> = api.list()
    suspend fun publish(request: PublishTeacherTaskRequest): Long {
        return api.publish(request).id.also { id -> check(id > 0) }
    }





}