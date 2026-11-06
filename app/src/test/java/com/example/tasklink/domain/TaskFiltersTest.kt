package com.example.tasklink.domain

import com.example.tasklink.data.model.AcademicTask
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskFiltersTest {

    private val referenceDate = LocalDate.of(2026, 11, 6)

    private val tasks = listOf(
        task("previous-week", "2026-11-01"),
        task("monday", "2026-11-02"),
        task("today", "2026-11-06"),
        task("sunday", "2026-11-08"),
        task("next-week", "2026-11-09")
    )

    private fun task(id: String, date: String) = AcademicTask(
        id = id,
        title = id,
        dueDate = LocalDate.parse(date)
    )

    @Test
    fun all_returnsEveryTask() {
        val result = filterTasks(
            tasks,
            TaskFilter.ALL,
            referenceDate
        )

        assertEquals(tasks, result)
    }

    @Test
    fun today_returnsOnlyCurrentDate() {
        val result = filterTasks(
            tasks,
            TaskFilter.TODAY,
            referenceDate
        )

        assertEquals(
            listOf("today"),
            result.map { it.id }
        )
    }

    @Test
    fun week_includesMondayAndSunday() {
        val result = filterTasks(
            tasks,
            TaskFilter.WEEK,
            referenceDate
        )

        assertEquals(
            listOf("monday", "today", "sunday"),
            result.map { it.id }
        )
    }

    @Test
    fun history_excludesTodayAndFutureDates() {
        val result = filterTasks(
            tasks,
            TaskFilter.HISTORY,
            referenceDate
        )

        assertEquals(
            listOf("previous-week", "monday"),
            result.map { it.id }
        )
    }

    @Test
    fun week_handlesChangeOfYear() {
        val dates = listOf(
            task("before", "2026-12-27"),
            task("monday", "2026-12-28"),
            task("new-year", "2027-01-01"),
            task("sunday", "2027-01-03"),
            task("after", "2027-01-04")
        )

        val result = filterTasks(
            dates,
            TaskFilter.WEEK,
            LocalDate.of(2027, 1, 1)
        )

        assertEquals(
            listOf("monday", "new-year", "sunday"),
            result.map { it.id }
        )
    }
}