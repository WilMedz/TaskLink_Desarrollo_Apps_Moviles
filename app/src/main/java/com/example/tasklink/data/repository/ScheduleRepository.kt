package com.example.tasklink.data.repository

import com.example.tasklink.data.model.ScheduleBlock
import kotlinx.coroutines.flow.Flow

interface ScheduleRepository {

    fun observeBlocks(): Flow<List<ScheduleBlock>>

    suspend fun addBlock(block: ScheduleBlock)
}