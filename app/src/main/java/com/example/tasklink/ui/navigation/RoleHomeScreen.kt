package com.example.tasklink.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.util.AppRole

private data class HomeModule(
    val number: String,
    val title: String,
    val description: String,
    val onClick: () -> Unit
)

@Composable
fun RoleHomeScreen(
    role: AppRole,
    onTasks: () -> Unit,
    onSchedule: () -> Unit,
    onMap: () -> Unit,
    onProfile: () -> Unit,
    onAccounts: (() -> Unit)? = null,
    onMyCourses: (() -> Unit)? = null,
    onAdminAssignments: (() -> Unit)? = null,
    onAdminEnrollments: (() -> Unit)? = null,
    onStudentSections: (() -> Unit)? = null

) {
    val canManage = role.canManageLocalAcademicData

    val title = when (role) {
        AppRole.ADMIN -> "Administración"
        AppRole.DOCENTE -> "Espacio docente"
        AppRole.ESTUDIANTE -> "Mi espacio"
        AppRole.TUTOR -> "Espacio familiar"
    }

    val subtitle = when (role) {
        AppRole.ADMIN ->
            "Organiza el trabajo académico."

        AppRole.DOCENTE ->
            "Tus actividades, en un mismo lugar."

        AppRole.ESTUDIANTE ->
            "Bienvenido a tu espacio de estudiante."

        AppRole.TUTOR ->
            "Bienvenido a tu espacio de apoderado."
    }

    val modules = buildList<HomeModule> {
        if (canManage) {
            add(
                HomeModule(
                    number = "01",
                    title = "Tareas",
                    description = "Crea y organiza actividades.",
                    onClick = onTasks
                )
            )
            add(
                HomeModule(
                    number = "02",
                    title = "Horario",
                    description = "Organiza cursos y clases.",
                    onClick = onSchedule
                )
            )
        }

        add(
            HomeModule(
                number = if (canManage) "03" else "01",
                title = "Mapa",
                description = "Explora el mapa a tu ritmo.",
                onClick = onMap
            )
        )
        add(
            HomeModule(
                number = if (canManage) "04" else "02",
                title = "Mi perfil",
                description = "Revisa tus preferencias.",
                onClick = onProfile
            )
        )

        if (role == AppRole.ADMIN) {
            onAccounts?.let { openAccounts ->
                add(
                    HomeModule(
                        number = "05",
                        title = "Usuarios",
                        description = "Consulta las cuentas y sus roles.",
                        onClick = openAccounts
                    )
                )
            }
            onAdminAssignments?.let { openAssignments ->
                add(
                    HomeModule(
                        number = "06",
                        title = "Asignaciones docentes",
                        description = "Asigna cursos y secciones a docentes.",
                        onClick = openAssignments
                    )
                )
            }
            onAdminEnrollments?.let { openEnrollments ->
                add(
                    HomeModule(
                        number = "07",
                        title = "Matrículas",
                        description = "Vincula estudiantes con sus secciones.",
                        onClick = openEnrollments
                    )
                )
            }
        }

        if (role == AppRole.DOCENTE) {
            onMyCourses?.let { openCourses ->
                add(
                    HomeModule(
                        number = "05",
                        title = "Mis cursos",
                        description = "Consulta los cursos y secciones a tu cargo.",
                        onClick = openCourses
                    )
                )
            }
        }

        if (role == AppRole.ESTUDIANTE) {
            onStudentSections?.let { openSections ->
                add(
                    HomeModule(
                        number = "03",
                        title = "Mi sección",
                        description = "Consulta tu matrícula escolar.",
                        onClick = openSections
                    )
                )
            }
        }
    }


    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val columns = if (
            maxWidth < 360.dp || fontScale > 1.3f
        ) {
            1
        } else {
            2
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 24.dp,
                end = 20.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                PageHeader(
                    title = title,
                    subtitle = subtitle
                )
            }

            item {
                HomeHero(
                    canManage = canManage,
                    onClick = if (canManage) onTasks else onProfile
                )
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Tu espacio",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "Todo lo que necesitas para continuar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(
                items = modules.chunked(columns)
            ) { rowModules ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowModules.forEach { module ->
                        HomeModuleCard(
                            module = module,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    repeat(columns - rowModules.size) {
                        Spacer(
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (canManage) {
                                "Tus registros"
                            } else {
                                "Servicios disponibles"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )

                        Text(
                            text = if (canManage) {
                                "Las tareas y los horarios actuales " +
                                        "se guardan en este dispositivo."
                            } else {
                                "La consulta de tareas y horarios " +
                                        "asociados a tu cuenta todavía " +
                                        "no está disponible."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHero(
    canManage: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2563EB),
                        Color(0xFF1E3A8A)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .padding(24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "CONECTA · ORGANIZA · AVANZA",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFDBEAFE)
            )

            Text(
                text = if (canManage) {
                    "Organiza tu jornada académica"
                } else {
                    "Tu comunidad, más conectada"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )

            Text(
                text = if (canManage) {
                    "Prepara tus actividades y encuentra " +
                            "tus herramientas en un solo lugar."
                } else {
                    "Explora el mapa y configura " +
                            "las preferencias de tu aplicación."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFDBEAFE)
            )

            Button(
                onClick = onClick,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF1E40AF)
                )
            ) {
                Text(
                    text = if (canManage) {
                        "Ver tareas"
                    } else {
                        "Ver mi perfil"
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeModuleCard(
    module: HomeModule,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = module.onClick,
        modifier = modifier.heightIn(min = 184.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = module.number,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }

            Text(
                text = module.title,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = module.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}