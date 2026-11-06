package com.example.tasklink.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(block: ScheduleEntity)

    @Query(
        """
        SELECT * FROM schedule_blocks
        ORDER BY dayOfWeek ASC, startTime ASC
        """
    )

    fun observeBlocks(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedule_blocks")
    suspend fun getBlocks(): List<ScheduleEntity>
}