package com.example.tasklink.data.repository

import com.example.tasklink.data.model.Course
import com.example.tasklink.data.model.SchoolSection
import kotlinx.coroutines.flow.Flow

interface AcademicCatalogRepository {

    fun observeCourses(): Flow<List<Course>>

    fun observeSections(): Flow<List<SchoolSection>>

    suspend fun addCourse(name: String)

    suspend fun addSection(name: String, grade: String)
}