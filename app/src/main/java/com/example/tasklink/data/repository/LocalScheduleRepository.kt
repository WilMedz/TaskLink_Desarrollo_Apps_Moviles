package com.example.tasklink.data.repository

import androidx.room.withTransaction
import com.example.tasklink.data.local.room.ScheduleEntity
import com.example.tasklink.data.local.room.TaskLinkDatabase
import com.example.tasklink.data.model.ScheduleBlock
import com.example.tasklink.domain.ScheduleValidator
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocalScheduleRepository(
    private val database: TaskLinkDatabase
) : ScheduleRepository {

    override fun observeBlocks(): Flow<List<ScheduleBlock>> {
        return database.scheduleDao()
            .observeBlocks()
            .map { entities ->
                entities.map { it.toModel() }
            }
    }

    override suspend fun addBlock(block: ScheduleBlock) {
        database.withTransaction {
            val existingBlocks = database.scheduleDao()
                .getBlocks()
                .map { it.toModel() }

            val errors = ScheduleValidator.validate(
                candidate = block,
                existingBlocks = existingBlocks
            )

            require(errors.isEmpty()) {
                errors.joinToString(separator = "\n")
            }

            database.scheduleDao().insert(
                ScheduleEntity(
                    id = block.id,
                    courseId = block.courseId,
                    sectionId = block.sectionId,
                    dayOfWeek = block.day.value,
                    startTime = block.startTime.toString(),
                    endTime = block.endTime.toString()
                )
            )
        }
    }

    private fun ScheduleEntity.toModel(): ScheduleBlock {
        return ScheduleBlock(
            id = id,
            courseId = courseId,
            sectionId = sectionId,
            day = DayOfWeek.of(dayOfWeek),
            startTime = LocalTime.parse(startTime),
            endTime = LocalTime.parse(endTime)
        )
    }
}