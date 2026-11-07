package com.example.tasklink.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRoleTest {

    @Test
    fun recognizedRoles_areParsed() {
        assertEquals(
            AppRole.ESTUDIANTE,
            AppRole.fromValue("ESTUDIANTE")
        )
        assertEquals(
            AppRole.DOCENTE,
            AppRole.fromValue("DOCENTE")
        )
        assertEquals(
            AppRole.TUTOR,
            AppRole.fromValue("TUTOR")
        )
        assertEquals(
            AppRole.ADMIN,
            AppRole.fromValue("ADMIN")
        )
    }

    @Test
    fun spacesAndLowercase_areNormalized() {
        assertEquals(
            AppRole.DOCENTE,
            AppRole.fromValue(" docente ")
        )
    }

    @Test
    fun missingOrUnknownRole_isRejected() {
        assertNull(AppRole.fromValue(null))
        assertNull(AppRole.fromValue(""))
        assertNull(AppRole.fromValue("otro"))
    }

    @Test
    fun studentAndGuardian_cannotManageLocalAcademicData() {
        assertFalse(
            AppRole.ESTUDIANTE.canManageLocalAcademicData
        )
        assertFalse(
            AppRole.TUTOR.canManageLocalAcademicData
        )
    }

    @Test
    fun teacherAndAdministrator_canManageLocalAcademicData() {
        assertTrue(
            AppRole.DOCENTE.canManageLocalAcademicData
        )
        assertTrue(
            AppRole.ADMIN.canManageLocalAcademicData
        )
    }
}