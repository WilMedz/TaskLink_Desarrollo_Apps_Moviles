package com.example.tasklink.data.local.room

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "schedule_blocks",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = SectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sectionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["sectionId"])
    ]
)
data class ScheduleEntity(
    @PrimaryKey
    val id: String,
    val courseId: String,
    val sectionId: String,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String
)