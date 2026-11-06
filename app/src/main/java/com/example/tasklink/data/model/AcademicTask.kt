package com.example.tasklink.data.model

import java.time.LocalDate

data class AcademicTask(
    val id: String,
    val title: String,
    val dueDate: LocalDate
)
//modelo independiente de la apntalla y sustituira taskdraft provisionalmente del viewmodel