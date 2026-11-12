package com.example.tasklink.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults

private enum class AppDestination(
    val route: String,
    val label: String,
    val symbol: String
) {
    HOME("inicio", "Inicio", "I"),
    TASKS("tareas", "Tareas", "T"),
    SCHEDULE("horario", "Horario", "H"),
    MAP("mapa", "Mapa", "M"),
    PROFILE("perfil", "Perfil", "P")
}

@Composable
fun TaskLinkNavigation(
    role: AppRole,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                AppDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        selected = currentDestination
                            ?.hierarchy
                            ?.any {
                                it.route == destination.route
                            } == true,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(
                                    navController.graph
                                        .findStartDestination().id
                                ) {
                                    saveState = true
                                }

                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Text(destination.symbol)
                        },
                        label = {
                            Text(destination.label)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppDestination.HOME.route) {
                RoleHomeScreen(
                    role = role,
                    onTasks = {
                        navController.navigate(AppDestination.TASKS.route) {
                            launchSingleTop = true
                        }
                    },
                    onSchedule = {
                        navController.navigate(AppDestination.SCHEDULE.route) {
                            launchSingleTop = true
                        }
                    },
                    onMap = {
                        navController.navigate(AppDestination.MAP.route) {
                            launchSingleTop = true
                        }
                    },
                    onProfile = {
                        navController.navigate(AppDestination.PROFILE.route) {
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
                        description = "La consulta de tareas de tu cuenta aún no está disponible."
                    )
                }
            }

            composable(AppDestination.SCHEDULE.route) {
                if (role.canManageLocalAcademicData) {
                    ScheduleScreen()
                } else {
                    SectionScreen(
                        title = "Mi horario",
                        description = "La consulta del horario de tu cuenta aún no está disponible."
                    )
                }
            }

            composable(AppDestination.MAP.route) {
                LocationScreen()
            }

            composable(AppDestination.PROFILE.route) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    TextButton(
                        onClick = onLogout,
                        modifier = Modifier.padding(
                            horizontal = 16.dp
                        )
                    ) {
                        Text("Cerrar sesión")
                    }

                    Box(
                        modifier = Modifier.weight(1f)
                    ) {
                        ProfileScreen()
                    }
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

private fun roleLabel(role: AppRole): String {
    return when (role) {
        AppRole.ESTUDIANTE -> "Estudiante"
        AppRole.DOCENTE -> "Docente"
        AppRole.TUTOR -> "Apoderado"
        AppRole.ADMIN -> "Administrador"
    }
}