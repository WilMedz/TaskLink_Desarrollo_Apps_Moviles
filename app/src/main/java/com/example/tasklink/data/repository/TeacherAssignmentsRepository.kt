package com.example.tasklink.data.repository

import retrofit2.http.GET

data class TeacherAssignment(
    val assignmentId: Long,
    val courseId: Long,
    val courseName: String,
    val sectionId: Long,
    val grade: String,
    val sectionName: String,
    val schoolYear: Int
)

interface TeacherAssignmentsApi {
    @GET("teacher/assignments")
    suspend fun list(): List<TeacherAssignment>
}

class TeacherAssignmentsRepository(
    private val api: TeacherAssignmentsApi
) {
    suspend fun list(): List<TeacherAssignment> = api.list()
}