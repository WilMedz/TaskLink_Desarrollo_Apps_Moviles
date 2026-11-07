package com.example.tasklink.util

import java.util.Locale

enum class AppRole {
    ESTUDIANTE,
    DOCENTE,
    TUTOR,
    ADMIN;

    val canManageLocalAcademicData: Boolean
        get() = this == DOCENTE || this == ADMIN

    companion object {

        @JvmStatic
        fun fromValue(value: String?): AppRole? {
            val normalized = value
                ?.trim()
                ?.uppercase(Locale.ROOT)
                ?: return null

            return entries.firstOrNull {
                it.name == normalized
            }
        }
    }
}