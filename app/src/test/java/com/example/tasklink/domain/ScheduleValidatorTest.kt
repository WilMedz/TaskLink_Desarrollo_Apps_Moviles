package com.example.tasklink.domain

import com.example.tasklink.data.model.ScheduleBlock
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleValidatorTest {

    private fun block(
        id: String = "new-block",
        courseId: String = "course-1",
        sectionId: String = "section-1",
        day: DayOfWeek = DayOfWeek.MONDAY,
        start: String = "08:00",
        end: String = "09:00"
    ) = ScheduleBlock(
        id = id,
        courseId = courseId,
        sectionId = sectionId,
        day = day,
        startTime = LocalTime.parse(start),
        endTime = LocalTime.parse(end)
    )

    @Test
    fun validBlock_hasNoErrors() {
        val errors = ScheduleValidator.validate(
            candidate = block(),
            existingBlocks = emptyList()
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun missingCourseAndSection_areRejected() {
        val errors = ScheduleValidator.validate(
            candidate = block(
                courseId = "",
                sectionId = " "
            ),
            existingBlocks = emptyList()
        )

        assertTrue(errors.contains("Selecciona un curso."))
        assertTrue(errors.contains("Selecciona una sección."))
    }

    @Test
    fun equalStartAndEnd_areRejected() {
        val errors = ScheduleValidator.validate(
            candidate = block(start = "08:00", end = "08:00"),
            existingBlocks = emptyList()
        )

        assertFalse(errors.isEmpty())
    }

    @Test
    fun endBeforeStart_isRejected() {
        val errors = ScheduleValidator.validate(
            candidate = block(start = "09:00", end = "08:00"),
            existingBlocks = emptyList()
        )

        assertFalse(errors.isEmpty())
    }

    @Test
    fun overlappingClassForSameSectionAndDay_isRejected() {
        val existing = block(
            id = "existing",
            start = "08:00",
            end = "10:00"
        )

        val candidate = block(
            start = "09:00",
            end = "11:00"
        )

        val errors = ScheduleValidator.validate(
            candidate,
            listOf(existing)
        )

        assertTrue(
            errors.contains(
                "La sección ya tiene una clase en ese horario."
            )
        )
    }

    @Test
    fun consecutiveClasses_areAllowed() {
        val existing = block(
            id = "existing",
            start = "08:00",
            end = "09:00"
        )

        val candidate = block(
            start = "09:00",
            end = "10:00"
        )

        val errors = ScheduleValidator.validate(
            candidate,
            listOf(existing)
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun sameHoursForDifferentSection_areAllowed() {
        val existing = block(
            id = "existing",
            sectionId = "section-2"
        )

        val errors = ScheduleValidator.validate(
            candidate = block(),
            existingBlocks = listOf(existing)
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun sameHoursOnDifferentDay_areAllowed() {
        val existing = block(
            id = "existing",
            day = DayOfWeek.TUESDAY
        )

        val errors = ScheduleValidator.validate(
            candidate = block(),
            existingBlocks = listOf(existing)
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun editingBlock_doesNotConflictWithItself() {
        val original = block(id = "same-id")

        val candidate = original.copy(
            endTime = LocalTime.of(9, 30)
        )

        val errors = ScheduleValidator.validate(
            candidate,
            listOf(original)
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun editingBlock_cannotOverlapAnotherBlock() {
        val original = block(
            id = "same-id",
            start = "08:00",
            end = "09:00"
        )

        val another = block(
            id = "another",
            start = "10:00",
            end = "11:00"
        )

        val candidate = original.copy(
            endTime = LocalTime.of(10, 30)
        )

        val errors = ScheduleValidator.validate(
            candidate,
            listOf(original, another)
        )

        assertFalse(errors.isEmpty())
    }
}