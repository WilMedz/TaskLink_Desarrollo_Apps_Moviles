package com.example.tasklink.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.util.AppRole

private data class HomeAction(
    val destination: AppDestination,
    val title: String,
    val description: String
)

@Composable
internal fun RoleHomeScreen(
    role: AppRole,
    onNavigate: (AppDestination) -> Unit
) {
    val title = when (role) {
        AppRole.ADMIN -> "Administración"
        AppRole.DOCENTE -> "Espacio docente"
        AppRole.ESTUDIANTE -> "Espacio estudiante"
        AppRole.TUTOR -> "Espacio familiar"
    }

    val primaryAction = when (role) {
        AppRole.ADMIN -> HomeAction(
            AppDestination.ADMIN_ACCOUNTS,
            "Revisar usuarios",
            "Comprueba las cuentas activas antes de asignar cursos y matricular estudiantes."
        )

        AppRole.DOCENTE -> HomeAction(
            AppDestination.TEACHER_COURSES,
            "Ver mis cursos",
            "Abre el curso y la sección donde quieres publicar o consultar tareas."
        )

        AppRole.ESTUDIANTE -> HomeAction(
            AppDestination.STUDENT_TASKS,
            "Ver tareas",
            "Revisa las tareas que te faltan y comprueba las que ya entregaste."
        )

        AppRole.TUTOR -> HomeAction(
            AppDestination.PROFILE,
            "Ver mi perfil",
            "Consulta la cuenta con la que ingresaste y sus preferencias."
        )
    }

    val actions = buildList {
        when (role) {
            AppRole.ADMIN -> {
                add(HomeAction(AppDestination.ADMIN_ASSIGNMENTS, "Asignar cursos", "Elige el curso, la sección y el docente."))
                add(HomeAction(AppDestination.ADMIN_ENROLLMENTS, "Matricular estudiantes", "Agrega estudiantes a una sección existente."))
            }

            AppRole.ESTUDIANTE -> {
                add(HomeAction(AppDestination.STUDENT_SECTION, "Mi sección", "Consulta tu año, grado y sección."))
            }

            AppRole.DOCENTE, AppRole.TUTOR -> Unit
        }

        if (role.canManageLocalAcademicData) {
            add(HomeAction(AppDestination.LOCAL_SCHEDULE, "Horario local", "Organiza las clases de este dispositivo."))
            add(HomeAction(AppDestination.LOCAL_TASKS, "Actividades locales", "Organiza las actividades de este dispositivo."))
        }

        add(HomeAction(AppDestination.MAP, "Mapa", "Consulta el mapa y la ubicación disponible."))
    }

    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth < 360.dp || fontScale > 1.3f) 1 else 2

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { PageHeader(title = title) }
            item {
                HomeHero(primaryAction, onClick = { onNavigate(primaryAction.destination) })
            }
            if (role == AppRole.TUTOR) {
                item {
                    Text(
                        text = "El seguimiento académico familiar aún está pendiente de habilitación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(actions.chunked(columns)) { rowActions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowActions.forEach { action ->
                        HomeActionCard(
                            action = action,
                            onClick = { onNavigate(action.destination) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowActions.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHero(action: HomeAction, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(colors = listOf(Color(0xFF2563EB), Color(0xFF1E3A8A))),
                shape = RoundedCornerShape(28.dp)
            )
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = action.description,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White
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
            Text(action.title)
        }
    }
}

@Composable
private fun HomeActionCard(
    action: HomeAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.heightIn(min = 116.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(action.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = action.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
