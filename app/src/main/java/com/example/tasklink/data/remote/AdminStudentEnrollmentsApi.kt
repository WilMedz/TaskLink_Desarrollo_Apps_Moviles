package com.example.tasklink.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

data class CreateStudentEnrollmentRequest(
    val studentUid: String,
    val sectionId: Long
)

data class CreatedStudentEnrollmentResponse(
    val id: Long? = null,
    val studentUid: String? = null,
    val sectionId: Long? = null
)

interface AdminStudentEnrollmentsApi {
    @POST("admin/student-enrollments")
    suspend fun createEnrollment(
        @Body request: CreateStudentEnrollmentRequest
    ): Response<CreatedStudentEnrollmentResponse>
}