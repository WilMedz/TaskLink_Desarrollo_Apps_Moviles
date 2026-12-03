package com.example.tasklink.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

data class CreateTeachingAssignmentRequest(
    val teacherUid: String,
    val courseId: Long,
    val sectionId: Long
)

data class CreatedTeachingAssignmentResponse(
    val id: Long? = null
)

data class AdminCourseResponse(
    val id: Long? = null,
    val name: String? = null
)

data class AdminSectionResponse(
    val id: Long? = null,
    val schoolYear: Int? = null,
    val grade: String? = null,
    val name: String? = null
)

data class CreateAdminCourseRequest(val name: String)

data class CreateAdminSectionRequest(
    val schoolYear: Int,
    val grade: String,
    val name: String
)
interface AdminTeachingAssignmentsApi {
    @GET("admin/courses")
    suspend fun listCourses(): Response<List<AdminCourseResponse?>>

    @GET("admin/sections")
    suspend fun listSections(): Response<List<AdminSectionResponse?>>

    @POST("admin/teaching-assignments")
    suspend fun createAssignment(
        @Body request: CreateTeachingAssignmentRequest
    ): Response<CreatedTeachingAssignmentResponse>

    @POST("admin/courses")
    suspend fun createCourse(
        @Body request: CreateAdminCourseRequest
    ): Response<AdminCourseResponse>

    @POST("admin/sections")
    suspend fun createSection(
        @Body request: CreateAdminSectionRequest
    ): Response<AdminSectionResponse>
}