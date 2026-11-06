package com.example.tasklink.data.model

import java.time.DayOfWeek
import java.time.LocalTime

data class ScheduleBlock(
    val id: String,
    val courseId: String,
    val sectionId: String,
    val day: DayOfWeek,
    val startTime: LocalTime,
    val endTime: LocalTime
)