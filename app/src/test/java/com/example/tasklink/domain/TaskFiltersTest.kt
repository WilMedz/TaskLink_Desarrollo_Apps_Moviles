package com.example.tasklink.domain

import com.example.tasklink.data.model.AcademicTask
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskFiltersTest {

    // Viernes 5 de noviembre de 2027.
    private val referenceDate = LocalDate.of(2027, 11, 5)

    private val tasks = listOf(
        task("previous-week", "2027-10-31"),
        task("monday", "2027-11-01"),
        task("today", "2027-11-05"),
        task("sunday", "2027-11-07"),
        task("next-week", "2027-11-08")
    )

    private fun task(
        id: String,
        date: String
    ): AcademicTask {
        return AcademicTask(
            id = id,
            title = id,
            dueDate = LocalDate.parse(date)
        )
    }

    @Test
    fun all_returnsEveryTask() {
        val result = filterTasks(
            tasks = tasks,
            filter = TaskFilter.ALL,
            referenceDate = referenceDate
        )

        assertEquals(tasks, result)
    }

    @Test
    fun today_returnsOnlyCurrentDate() {
        val result = filterTasks(
            tasks = tasks,
            filter = TaskFilter.TODAY,
            referenceDate = referenceDate
        )

        assertEquals(
            listOf("today"),
            result.map { it.id }
        )
    }

    @Test
    fun week_includesMondayAndSunday() {
        val result = filterTasks(
            tasks = tasks,
            filter = TaskFilter.WEEK,
            referenceDate = referenceDate
        )

        assertEquals(
            listOf("monday", "today", "sunday"),
            result.map { it.id }
        )
    }

    @Test
    fun history_excludesTodayAndFutureDates() {
        val result = filterTasks(
            tasks = tasks,
            filter = TaskFilter.HISTORY,
            referenceDate = referenceDate
        )

        assertEquals(
            listOf("previous-week", "monday"),
            result.map { it.id }
        )
    }

    @Test
    fun week_handlesChangeOfYear() {
        // Semana del lunes 27/12/2027 al domingo 02/01/2028.
        val dates = listOf(
            task("before", "2027-12-26"),
            task("monday", "2027-12-27"),
            task("new-year", "2028-01-01"),
            task("sunday", "2028-01-02"),
            task("after", "2028-01-03")
        )

        val result = filterTasks(
            tasks = dates,
            filter = TaskFilter.WEEK,
            referenceDate = LocalDate.of(2028, 1, 1)
        )

        assertEquals(
            listOf("monday", "new-year", "sunday"),
            result.map { it.id }
        )
    }
}