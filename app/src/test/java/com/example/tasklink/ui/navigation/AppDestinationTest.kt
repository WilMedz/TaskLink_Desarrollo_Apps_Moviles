package com.example.tasklink.ui.navigation

import com.example.tasklink.util.AppRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDestinationTest {

    @Test
    fun `cada rol recibe accesos habilitados y distintos`() {
        AppRole.entries.forEach { role ->
            val tabs = topLevelDestinations(role)

            assertEquals(AppDestination.HOME, tabs.first())
            assertEquals(AppDestination.PROFILE, tabs.last())
            assertEquals(tabs.size, tabs.distinct().size)
            assertTrue(tabs.all { it.isAvailableTo(role) })
        }
    }

    @Test
    fun `la barra muestra las acciones academicas del rol`() {
        assertEquals(
            listOf(AppDestination.STUDENT_TASKS, AppDestination.STUDENT_SECTION, AppDestination.MAP),
            topLevelDestinations(AppRole.ESTUDIANTE).drop(1).dropLast(1)
        )
        assertTrue(AppDestination.TEACHER_COURSES in topLevelDestinations(AppRole.DOCENTE))
        assertTrue(
            setOf(
                AppDestination.ADMIN_ACCOUNTS,
                AppDestination.ADMIN_ASSIGNMENTS,
                AppDestination.ADMIN_ENROLLMENTS
            ).all { it in topLevelDestinations(AppRole.ADMIN) }
        )
    }

    @Test
    fun `tutor solo accede a inicio mapa y perfil`() {
        val allowed = listOf(AppDestination.HOME, AppDestination.MAP, AppDestination.PROFILE)

        assertEquals(allowed, topLevelDestinations(AppRole.TUTOR))
        assertEquals(allowed, AppDestination.entries.filter { it.isAvailableTo(AppRole.TUTOR) })
    }

    @Test
    fun `las actividades locales siguen disponibles para administracion y docentes`() {
        val localTasks = AppDestination.LOCAL_TASKS

        assertTrue(localTasks.isAvailableTo(AppRole.ADMIN))
        assertTrue(localTasks.isAvailableTo(AppRole.DOCENTE))
        assertFalse(localTasks.isAvailableTo(AppRole.ESTUDIANTE))
        assertFalse(localTasks.isAvailableTo(AppRole.TUTOR))
    }
}
