package com.example.tasklink.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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

private enum class AppDestination(
    val route: String,
    val label: String,
    val symbol: String
) {
    HOME("inicio", "Inicio", "I"),
    TASKS("tareas", "Tareas", "T"),
    SCHEDULE("horario", "Horario", "H"),
    PROFILE("perfil", "Perfil", "P")
}

@Composable
fun TaskLinkNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentDestination
                            ?.hierarchy
                            ?.any { it.route == destination.route } == true,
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
                            Text(text = destination.symbol)
                        },
                        label = {
                            Text(text = destination.label)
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
                SectionScreen(
                    title = "TaskLink",
                    description = "Gestión académica"
                )
            }

            composable(AppDestination.TASKS.route) {
                SectionScreen(
                    title = "Tareas",
                    description = "La lista de tareas se implementará aquí."
                )
            }

            composable(AppDestination.SCHEDULE.route) {
                SectionScreen(
                    title = "Horario",
                    description = "El horario semanal se implementará aquí."
                )
            }

            composable(AppDestination.PROFILE.route) {
                SectionScreen(
                    title = "Perfil",
                    description = "Las preferencias se implementarán aquí."
                )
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
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}