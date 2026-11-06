package com.example.tasklink.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sections")
data class SectionEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val grade: String
)