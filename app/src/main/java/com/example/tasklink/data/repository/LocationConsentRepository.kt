package com.example.tasklink.data.repository

import kotlinx.coroutines.flow.StateFlow

interface LocationConsentRepository {

    val privacyAccepted: StateFlow<Boolean>

    fun setPrivacyConsent(accepted: Boolean)
}