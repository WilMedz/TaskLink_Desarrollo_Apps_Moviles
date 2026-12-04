package com.example.tasklink.ui.navigation

import com.example.tasklink.util.AppRole

internal const val ENROLLMENT_SECTION_ID = "sectionId"

internal enum class AppDestination(val route: String, val label: String) {
    HOME("inicio", "Inicio"),
    STUDENT_TASKS("tareas-de-mi-seccion", "Tareas"),
    STUDENT_SECTION("mi-seccion", "Mi sección"),
    TEACHER_COURSES("mis-cursos", "Mis cursos"),
    ADMIN_ACCOUNTS("usuarios", "Usuarios"),
    ADMIN_ASSIGNMENTS("asignaciones-docentes", "Asignar"),
    ADMIN_ENROLLMENTS("matriculas", "Matrículas"),
    LOCAL_TASKS("tareas", "Actividades locales"),
    LOCAL_SCHEDULE("horario", "Horario"),
    MAP("mapa", "Mapa"),
    PROFILE("perfil", "Perfil");

    val routePattern: String
        get() = if (this == ADMIN_ENROLLMENTS) {
            "$route?$ENROLLMENT_SECTION_ID={$ENROLLMENT_SECTION_ID}"
        } else {
            route
        }

    fun isAvailableTo(role: AppRole): Boolean = when (this) {
        HOME, MAP, PROFILE -> true
        STUDENT_TASKS, STUDENT_SECTION -> role == AppRole.ESTUDIANTE
        TEACHER_COURSES -> role == AppRole.DOCENTE
        ADMIN_ACCOUNTS, ADMIN_ASSIGNMENTS, ADMIN_ENROLLMENTS -> role == AppRole.ADMIN
        LOCAL_TASKS, LOCAL_SCHEDULE -> role.canManageLocalAcademicData
    }
}

internal fun topLevelDestinations(role: AppRole): List<AppDestination> {
    val shortcuts = when (role) {
        AppRole.ADMIN -> listOf(
            AppDestination.ADMIN_ACCOUNTS,
            AppDestination.ADMIN_ASSIGNMENTS,
            AppDestination.ADMIN_ENROLLMENTS
        )

        AppRole.DOCENTE -> listOf(
            AppDestination.TEACHER_COURSES,
            AppDestination.LOCAL_SCHEDULE,
            AppDestination.MAP
        )

        AppRole.ESTUDIANTE -> listOf(
            AppDestination.STUDENT_TASKS,
            AppDestination.STUDENT_SECTION,
            AppDestination.MAP
        )

        AppRole.TUTOR -> listOf(AppDestination.MAP)
    }
    return listOf(AppDestination.HOME) + shortcuts + AppDestination.PROFILE
}
