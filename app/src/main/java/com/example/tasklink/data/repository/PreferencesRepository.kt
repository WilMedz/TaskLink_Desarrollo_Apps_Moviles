package com.example.tasklink.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore by preferencesDataStore(
    name = "user_preferences"
)

class PreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {

    constructor(context: Context) : this(
        context.applicationContext.userPreferencesDataStore
    )

    val notificationsEnabled: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[NOTIFICATIONS_ENABLED] ?: true
        }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[NOTIFICATIONS_ENABLED] = enabled
        }
    }

    private companion object {
        val NOTIFICATIONS_ENABLED =
            booleanPreferencesKey("notifications_enabled")
    }
}