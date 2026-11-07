package com.example.tasklink.data.location

import android.location.Location
import kotlinx.coroutines.flow.Flow

interface LocationSource {

    fun getLocationUpdates(
        intervalMs: Long = 30_000L
    ): Flow<Location>
}