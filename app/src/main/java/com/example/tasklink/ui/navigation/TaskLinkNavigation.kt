package com.example.tasklink.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.ui.location.LocationScreen
import com.example.tasklink.ui.profile.ProfileScreen
import com.example.tasklink.ui.schedule.ScheduleScreen
import com.example.tasklink.ui.tasks.TasksScreen
import com.example.tasklink.util.AppRole
import com.example.tasklink.ui.admin.AdminAccountsScreen
import com.example.tasklink.ui.teacher.TeacherAssignmentsScreen
import com.example.tasklink.ui.admin.AdminTeachingAssignmentsScreen
import com.example.tasklink.ui.admin.AdminStudentEnrollmentsScreen
import com.example.tasklink.ui.student.StudentSectionsScreen
import com.example.tasklink.ui.student.StudentTasksScreen
private enum class AppDestination(
    val route: String,
    val label: String
) {
    HOME("inicio", "Inicio"),
    TASKS("tareas", "Tareas"),
    SCHEDULE("horario", "Horario"),
    MAP("mapa", "Mapa"),
    PROFILE("perfil", "Perfil")
}

@Composable
fun TaskLinkNavigation(
    role: AppRole,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun navigateTo(destination: AppDestination) {
        navController.navigate(destination.route) {
            popUpTo(
                navController.graph.findStartDestination().id
            ) {
                saveState = true
            }

            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = 12.dp,
                        vertical = 8.dp
                    )
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(
                            left = 0,
                            top = 0,
                            right = 0,
                            bottom = 0
                        )
                    ) {
                        AppDestination.entries.forEach { destination ->
                            val selected = currentDestination
                                ?.hierarchy
                                ?.any {
                                    it.route == destination.route
                                } == true

                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navigateTo(destination)
                                },
                                icon = {
                                    DestinationIcon(
                                        destination = destination
                                    )
                                },
                                label = {
                                    Text(
                                        text = destination.label,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor =
                                        MaterialTheme.colorScheme.primary,
                                    selectedTextColor =
                                        MaterialTheme.colorScheme.primary,
                                    indicatorColor =
                                        MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor =
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor =
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(AppDestination.HOME.route) {
                RoleHomeScreen(
                    role = role,
                    onTasks = {
                        navigateTo(AppDestination.TASKS)
                    },
                    onSchedule = {
                        navigateTo(AppDestination.SCHEDULE)
                    },
                    onMap = {
                        navigateTo(AppDestination.MAP)
                    },
                    onProfile = {
                        navigateTo(AppDestination.PROFILE)
                    },
                    onAccounts = {
                        navController.navigate("usuarios") {
                            launchSingleTop = true
                        }
                    },
                    onMyCourses ={
                        navController.navigate("mis-cursos"){
                            launchSingleTop=true
                        }
                    },
                    onAdminAssignments = {
                        navController.navigate("asignaciones-docentes") {
                            launchSingleTop = true
                        }
                    },
                    onAdminEnrollments = {
                        navController.navigate("matriculas") {
                            launchSingleTop = true
                        }
                    },

                    onStudentSections = {
                        navController.navigate("mi-seccion") {
                            launchSingleTop = true
                        }
                    }

                )
            }

            composable(AppDestination.TASKS.route) {
                if (role.canManageLocalAcademicData) {
                    TasksScreen()
                } else {
                    SectionScreen(
                        title = "Mis tareas",
                        description = "La consulta de tareas de tu " +
                                "cuenta aún no está disponible."
                    )
                }
            }

            composable(AppDestination.SCHEDULE.route) {
                if (role.canManageLocalAcademicData) {
                    ScheduleScreen()
                } else {
                    SectionScreen(
                        title = "Mi horario",
                        description = "La consulta del horario de tu " +
                                "cuenta aún no está disponible."
                    )
                }
            }

            composable(AppDestination.MAP.route) {
                LocationScreen()
            }

            composable(AppDestination.PROFILE.route) {
                ProfileScreen(
                    onLogout = onLogout
                )
            }

            composable("usuarios") {
                if (role == AppRole.ADMIN) {
                    AdminAccountsScreen(
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                } else {
                    SectionScreen(
                        title = "Acceso restringido",
                        description = "Esta sección requiere una cuenta administradora."
                    )
                }
            }

            composable("asignaciones-docentes") {
                if (role == AppRole.ADMIN) {
                    AdminTeachingAssignmentsScreen(
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    SectionScreen(
                        title = "Acceso restringido",
                        description = "Esta sección requiere una cuenta administradora."
                    )
                }
            }
            composable("matriculas") {
                if (role == AppRole.ADMIN) {
                    AdminStudentEnrollmentsScreen(
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    SectionScreen(
                        title = "Acceso restringido",
                        description = "Esta sección requiere una cuenta administradora."
                    )
                }
            }

            composable("mis-cursos") {
                if (role == AppRole.DOCENTE) {
                    TeacherAssignmentsScreen(
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    SectionScreen(
                        title = "Acceso restringido",
                        description = "Esta sección requiere una cuenta docente."
                    )
                }
            }

            composable("mi-seccion") {
                if (role == AppRole.ESTUDIANTE) {
                    StudentSectionsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenTasks = {
                            navController.navigate("tareas-de-mi-seccion") {
                                launchSingleTop = true
                            }
                        }
                    )
                } else {
                    SectionScreen(
                        title = "Acceso restringido",
                        description = "Esta sección requiere una cuenta de estudiante."
                    )
                }
            }

            composable("tareas-de-mi-seccion") {
                if (role == AppRole.ESTUDIANTE) {
                    StudentTasksScreen(onBack = { navController.popBackStack() })
                } else {
                    SectionScreen(
                        title = "Acceso restringido",
                        description = "Esta sección requiere una cuenta de estudiante."
                    )
                }
            }






        }
    }
}

@Composable
private fun SectionScreen(
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            title = title,
            subtitle = description
        )
    }
}

@Composable
private fun DestinationIcon(
    destination: AppDestination
) {
    val color = LocalContentColor.current

    val iconPath = remember(destination) {
        Path().apply {
            when (destination) {
                AppDestination.HOME -> {
                    moveTo(3f, 10f)
                    lineTo(12f, 3f)
                    lineTo(21f, 10f)

                    moveTo(5f, 9f)
                    lineTo(5f, 21f)
                    lineTo(10f, 21f)
                    lineTo(10f, 15f)
                    lineTo(14f, 15f)
                    lineTo(14f, 21f)
                    lineTo(19f, 21f)
                    lineTo(19f, 9f)
                }

                AppDestination.TASKS -> {
                    moveTo(5f, 3f)
                    lineTo(19f, 3f)
                    lineTo(19f, 21f)
                    lineTo(5f, 21f)
                    close()

                    moveTo(8f, 8f)
                    lineTo(9f, 9f)
                    lineTo(11f, 7f)

                    moveTo(13f, 8f)
                    lineTo(16f, 8f)

                    moveTo(8f, 13f)
                    lineTo(9f, 14f)
                    lineTo(11f, 12f)

                    moveTo(13f, 13f)
                    lineTo(16f, 13f)

                    moveTo(8f, 18f)
                    lineTo(16f, 18f)
                }

                AppDestination.SCHEDULE -> {
                    moveTo(4f, 5f)
                    lineTo(20f, 5f)
                    lineTo(20f, 21f)
                    lineTo(4f, 21f)
                    close()

                    moveTo(8f, 3f)
                    lineTo(8f, 7f)

                    moveTo(16f, 3f)
                    lineTo(16f, 7f)

                    moveTo(4f, 10f)
                    lineTo(20f, 10f)

                    moveTo(8f, 14f)
                    lineTo(10f, 14f)

                    moveTo(14f, 14f)
                    lineTo(16f, 14f)

                    moveTo(8f, 18f)
                    lineTo(10f, 18f)
                }

                AppDestination.MAP -> {
                    moveTo(3f, 5f)
                    lineTo(9f, 3f)
                    lineTo(15f, 5f)
                    lineTo(21f, 3f)
                    lineTo(21f, 19f)
                    lineTo(15f, 21f)
                    lineTo(9f, 19f)
                    lineTo(3f, 21f)
                    close()

                    moveTo(9f, 3f)
                    lineTo(9f, 19f)

                    moveTo(15f, 5f)
                    lineTo(15f, 21f)
                }

                AppDestination.PROFILE -> {
                    moveTo(16f, 7f)
                    cubicTo(16f, 9.2f, 14.2f, 11f, 12f, 11f)
                    cubicTo(9.8f, 11f, 8f, 9.2f, 8f, 7f)
                    cubicTo(8f, 4.8f, 9.8f, 3f, 12f, 3f)
                    cubicTo(14.2f, 3f, 16f, 4.8f, 16f, 7f)
                    close()

                    moveTo(4f, 21f)
                    lineTo(4f, 19f)
                    cubicTo(4f, 15.8f, 7.6f, 14f, 12f, 14f)
                    cubicTo(16.4f, 14f, 20f, 15.8f, 20f, 19f)
                    lineTo(20f, 21f)
                }
            }
        }
    }

    Canvas(
        modifier = Modifier.size(24.dp)
    ) {
        scale(
            scale = size.minDimension / 24f,
            pivot = Offset.Zero
        ) {
            drawPath(
                path = iconPath,
                color = color,
                style = Stroke(
                    width = 1.8f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}