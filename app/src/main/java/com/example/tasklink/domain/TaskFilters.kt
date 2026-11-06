package com.example.tasklink.domain

import com.example.tasklink.data.model.AcademicTask
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class TaskFilter(val label: String) {
    ALL("Todas"),
    TODAY("Hoy"),
    WEEK("Semana"),
    HISTORY("Historial")
}

fun filterTasks(
    tasks: List<AcademicTask>,
    filter: TaskFilter,
    referenceDate: LocalDate
): List<AcademicTask> {
    val monday = referenceDate.with(
        TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
    )

    val sunday = monday.plusDays(6)

    return tasks.filter { task ->
        when (filter) {
            TaskFilter.ALL -> true

            TaskFilter.TODAY ->
                task.dueDate == referenceDate

            TaskFilter.WEEK ->
                !task.dueDate.isBefore(monday) &&
                        !task.dueDate.isAfter(sunday)

            TaskFilter.HISTORY ->
                task.dueDate.isBefore(referenceDate)
        }
    }
}