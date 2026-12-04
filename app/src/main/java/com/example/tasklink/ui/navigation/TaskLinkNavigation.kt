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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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

@Composable
fun TaskLinkNavigation(
    role: AppRole,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val tabs = remember(role) { topLevelDestinations(role) }

    fun navigateTo(
        destination: AppDestination,
        keepBackStack: Boolean = false,
        initialSectionId: Long? = null
    ) {
        if (navController.currentDestination?.route == destination.routePattern) return

        val route = if (initialSectionId == null) {
            destination.route
        } else {
            "${destination.route}?$ENROLLMENT_SECTION_ID=$initialSectionId"
        }
        navController.navigate(route) {
            if (!keepBackStack && destination in tabs) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                restoreState = true
            }
            launchSingleTop = true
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
                        tabs.forEach { destination ->
                            val selected = currentDestination
                                ?.hierarchy
                                ?.any {
                                    it.route == destination.routePattern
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
            AppDestination.entries.forEach { destination ->
                val arguments = if (destination == AppDestination.ADMIN_ENROLLMENTS) {
                    listOf(navArgument(ENROLLMENT_SECTION_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    })
                } else {
                    emptyList()
                }
                composable(destination.routePattern, arguments = arguments) { entry ->
                    if (!destination.isAvailableTo(role)) {
                        SectionScreen(
                            title = "Acceso restringido",
                            description = "Esta pantalla requiere un rol autorizado."
                        )
                    } else {
                        when (destination) {
                            AppDestination.HOME -> RoleHomeScreen(
                                role = role,
                                onNavigate = { navigateTo(it) }
                            )

                            AppDestination.LOCAL_TASKS -> TasksScreen()
                            AppDestination.LOCAL_SCHEDULE -> ScheduleScreen()
                            AppDestination.MAP -> LocationScreen()
                            AppDestination.PROFILE -> ProfileScreen(onLogout = onLogout)
                            AppDestination.ADMIN_ACCOUNTS -> AdminAccountsScreen(
                                onBack = { navController.popBackStack() },
                                onOpenAssignments = { navigateTo(AppDestination.ADMIN_ASSIGNMENTS) }
                            )

                            AppDestination.ADMIN_ASSIGNMENTS -> AdminTeachingAssignmentsScreen(
                                onBack = { navController.popBackStack() },
                                onOpenAccounts = { navigateTo(AppDestination.ADMIN_ACCOUNTS) },
                                onOpenEnrollments = { sectionId ->
                                    navigateTo(
                                        AppDestination.ADMIN_ENROLLMENTS,
                                        keepBackStack = true,
                                        initialSectionId = sectionId
                                    )
                                }
                            )

                            AppDestination.ADMIN_ENROLLMENTS -> AdminStudentEnrollmentsScreen(
                                initialSectionId = entry.arguments?.getLong(ENROLLMENT_SECTION_ID)
                                    ?.takeIf { it > 0 },
                                onBack = { navController.popBackStack() },
                                onOpenAccounts = { navigateTo(AppDestination.ADMIN_ACCOUNTS) },
                                onOpenAssignments = { navigateTo(AppDestination.ADMIN_ASSIGNMENTS) }
                            )

                            AppDestination.TEACHER_COURSES -> TeacherAssignmentsScreen(
                                onBack = { navController.popBackStack() }
                            )

                            AppDestination.STUDENT_SECTION -> StudentSectionsScreen(
                                onBack = { navController.popBackStack() },
                                onOpenTasks = {
                                    navigateTo(AppDestination.STUDENT_TASKS, keepBackStack = true)
                                }
                            )

                            AppDestination.STUDENT_TASKS -> {
                                val fromSection = navController.previousBackStackEntry
                                    ?.destination?.route == AppDestination.STUDENT_SECTION.route
                                val openSection: (() -> Unit)? = if (fromSection) null else {
                                    { navigateTo(AppDestination.STUDENT_SECTION) }
                                }

                                StudentTasksScreen(
                                    onBack = { navController.popBackStack() },
                                    backLabel = if (fromSection) "Volver a mi sección" else "Volver al inicio",
                                    onOpenSection = openSection
                                )
                            }
                        }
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

                AppDestination.LOCAL_TASKS,
                AppDestination.STUDENT_TASKS,
                AppDestination.ADMIN_ENROLLMENTS -> {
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

                AppDestination.LOCAL_SCHEDULE -> {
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

                AppDestination.TEACHER_COURSES,
                AppDestination.STUDENT_SECTION -> {
                    moveTo(12f, 5f)
                    cubicTo(9f, 3f, 6f, 3f, 3f, 4f)
                    lineTo(3f, 19f)
                    cubicTo(6f, 18f, 9f, 18f, 12f, 20f)
                    cubicTo(15f, 18f, 18f, 18f, 21f, 19f)
                    lineTo(21f, 4f)
                    cubicTo(18f, 3f, 15f, 3f, 12f, 5f)
                    close()
                    moveTo(12f, 5f)
                    lineTo(12f, 20f)
                }

                AppDestination.ADMIN_ACCOUNTS -> {
                    addOval(Rect(5f, 3f, 13f, 11f))
                    moveTo(2f, 21f)
                    lineTo(2f, 19f)
                    cubicTo(2f, 13f, 16f, 13f, 16f, 19f)
                    lineTo(16f, 21f)
                    addOval(Rect(16f, 5f, 22f, 11f))
                    moveTo(19f, 14f)
                    cubicTo(21f, 14f, 23f, 16f, 23f, 19f)
                    lineTo(23f, 21f)
                }

                AppDestination.ADMIN_ASSIGNMENTS -> {
                    addOval(Rect(3f, 3f, 9f, 9f))
                    addOval(Rect(15f, 15f, 21f, 21f))
                    moveTo(9f, 6f)
                    lineTo(18f, 6f)
                    lineTo(18f, 15f)
                    moveTo(15f, 12f)
                    lineTo(18f, 15f)
                    lineTo(21f, 12f)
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
