package com.example.tasklink.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocationPrivacyRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _privacyAccepted = MutableStateFlow(
        prefs.getBoolean(KEY_PRIVACY_ACCEPTED, false)
    )
    val privacyAccepted: StateFlow<Boolean> = _privacyAccepted.asStateFlow()

    fun setPrivacyConsent(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVACY_ACCEPTED, accepted).apply()
        _privacyAccepted.value = accepted
    }

    companion object {
        private const val PREFS_NAME = "tasklink_location_privacy_prefs"
        private const val KEY_PRIVACY_ACCEPTED = "key_location_privacy_accepted"
    }
}
