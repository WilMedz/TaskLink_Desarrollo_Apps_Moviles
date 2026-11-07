package com.example.tasklink.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocationPrivacyRepository(
    context: Context
) : LocationConsentRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    private val _privacyAccepted = MutableStateFlow(
        prefs.getBoolean(KEY_PRIVACY_ACCEPTED, false)
    )

    override val privacyAccepted: StateFlow<Boolean> =
        _privacyAccepted.asStateFlow()

    override fun setPrivacyConsent(accepted: Boolean) {
        prefs.edit()
            .putBoolean(KEY_PRIVACY_ACCEPTED, accepted)
            .apply()

        _privacyAccepted.value = accepted
    }

    private companion object {
        const val PREFS_NAME = "tasklink_location_privacy_prefs"
        const val KEY_PRIVACY_ACCEPTED =
            "key_location_privacy_accepted"
    }
}