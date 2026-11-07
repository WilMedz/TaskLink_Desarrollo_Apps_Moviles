package com.example.tasklink.data.model

import java.time.LocalDate

data class AcademicTask(
    val id: String,
    val title: String,
    val dueDate: LocalDate,
    val courseId: String? = null,
    val sectionId: String? = null
)