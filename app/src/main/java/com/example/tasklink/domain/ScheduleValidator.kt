package com.example.tasklink.domain

import com.example.tasklink.data.model.ScheduleBlock

object ScheduleValidator {

    fun validate(
        candidate: ScheduleBlock,
        existingBlocks: List<ScheduleBlock>
    ): List<String> {
        val errors = mutableListOf<String>()

        if (candidate.id.isBlank()) {
            errors.add("El identificador es obligatorio.")
        }

        if (candidate.courseId.isBlank()) {
            errors.add("Selecciona un curso.")
        }

        if (candidate.sectionId.isBlank()) {
            errors.add("Selecciona una sección.")
        }

        val validTimeRange =
            candidate.endTime.isAfter(candidate.startTime)

        if (!validTimeRange) {
            errors.add(
                "La hora final debe ser posterior a la inicial."
            )
        }

        if (
            validTimeRange &&
            candidate.sectionId.isNotBlank()
        ) {
            val overlaps = existingBlocks.any { existing ->
                existing.id != candidate.id &&
                        existing.sectionId == candidate.sectionId &&
                        existing.day == candidate.day &&
                        candidate.startTime.isBefore(existing.endTime) &&
                        candidate.endTime.isAfter(existing.startTime)
            }

            if (overlaps) {
                errors.add(
                    "La sección ya tiene una clase en ese horario."
                )
            }
        }

        return errors
    }
}