package com.example.tasklink.data.repository

import retrofit2.http.GET

data class StudentSection(
    val id: Long,
    val schoolYear: Int,
    val grade: String,
    val name: String
)

interface StudentSectionsApi {
    @GET("student/sections")
    suspend fun list(): List<StudentSection>
}

class StudentSectionsRepository(
    private val api: StudentSectionsApi
) {
    suspend fun list(): List<StudentSection> = api.list()
}