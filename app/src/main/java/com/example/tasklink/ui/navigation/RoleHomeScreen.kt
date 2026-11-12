package com.example.tasklink.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.util.AppRole

@Composable
fun RoleHomeScreen(
    role: AppRole,
    onTasks: () -> Unit,
    onSchedule: () -> Unit,
    onMap: () -> Unit,
    onProfile: () -> Unit
) {
    val title = when (role) {
        AppRole.ADMIN -> "Administración"
        AppRole.DOCENTE -> "Espacio docente"
        AppRole.ESTUDIANTE -> "Espacio del estudiante"
        AppRole.TUTOR -> "Espacio del apoderado"
    }

    val subtitle = when (role) {
        AppRole.ADMIN ->
            "Organiza el trabajo académico desde un mismo lugar."

        AppRole.DOCENTE ->
            "Prepara actividades y organiza tus horarios."

        AppRole.ESTUDIANTE ->
            "Encuentra tus accesos y preferencias."

        AppRole.TUTOR ->
            "Consulta los servicios disponibles para tu cuenta."
    }

    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            PageHeader(
                title = title,
                subtitle = subtitle
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tu espacio de trabajo",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = if (role.canManageLocalAcademicData) {
                            "Gestiona tareas, cursos y secciones. " +
                                    "Los registros actuales se guardan " +
                                    "en este dispositivo."
                        } else {
                            "La consulta de tareas y horarios asociados " +
                                    "a tu cuenta aún no está disponible."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Text(
                text = "Accesos",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (role.canManageLocalAcademicData) {
            item {
                HomeAccessCard(
                    title = "Tareas",
                    description = "Crea, revisa y actualiza actividades.",
                    action = "Gestionar tareas",
                    onClick = onTasks
                )
            }

            item {
                HomeAccessCard(
                    title = "Horario",
                    description = "Organiza cursos, secciones y clases.",
                    action = "Organizar horario",
                    onClick = onSchedule
                )
            }
        }

        item {
            HomeAccessCard(
                title = "Mapa",
                description = "Explora el mapa. Compartir tu ubicación es opcional.",
                action = "Abrir mapa",
                onClick = onMap
            )
        }

        item {
            HomeAccessCard(
                title = "Perfil",
                description = "Revisa las preferencias de la aplicación.",
                action = "Ver perfil",
                onClick = onProfile
            )
        }
    }
}

@Composable
private fun HomeAccessCard(
    title: String,
    description: String,
    action: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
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
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(onClick = onClick) {
                Text(action)
            }
        }
    }
}