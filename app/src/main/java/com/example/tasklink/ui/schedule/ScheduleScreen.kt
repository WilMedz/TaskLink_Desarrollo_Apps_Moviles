package com.example.tasklink.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.data.local.room.TaskLinkDatabase
import com.example.tasklink.data.repository.LocalAcademicCatalogRepository
import com.example.tasklink.data.repository.LocalScheduleRepository
import com.example.tasklink.viewmodel.ScheduleViewModel
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import com.example.tasklink.ui.components.PageHeader

@Composable
fun ScheduleScreen() {
    val applicationContext = LocalContext.current.applicationContext

    val database = remember(applicationContext) {
        TaskLinkDatabase.getInstance(applicationContext)
    }

    val catalogRepository = remember(database) {
        LocalAcademicCatalogRepository(database)
    }

    val scheduleRepository = remember(database) {
        LocalScheduleRepository(database)
    }

    val factory = remember(catalogRepository, scheduleRepository) {
        ScheduleViewModel.factory(
            catalogRepository = catalogRepository,
            scheduleRepository = scheduleRepository
        )
    }

    val scheduleViewModel: ScheduleViewModel = viewModel(
        factory = factory
    )

    val state by scheduleViewModel.uiState.collectAsStateWithLifecycle()
    val enabled = !state.isLoading && !state.isSaving

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PageHeader(
                title = "Horario académico",
                subtitle = "Gestiona cursos, secciones y bloques de clase.",
                modifier = Modifier.padding(top = 24.dp)
            )
        }
        if (state.isLoading) {
            item {
                CircularProgressIndicator()
            }
        }

        state.message?.let { message ->
            item {
                Column {
                    Text(message)

                    TextButton(
                        onClick = scheduleViewModel::dismissMessage
                    ) {
                        Text("Cerrar mensaje")
                    }
                }
            }
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Registrar curso",
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = state.courseName,
                    onValueChange = scheduleViewModel::onCourseNameChanged,
                    label = { Text("Nombre del curso") },
                    enabled = enabled,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = scheduleViewModel::addCourse,
                    enabled = enabled
                ) {
                    Text("Registrar curso")
                }
            }
        }

        item {
            HorizontalDivider()
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Registrar sección",
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = state.grade,
                    onValueChange = scheduleViewModel::onGradeChanged,
                    label = { Text("Grado y nivel") },
                    placeholder = {
                        Text("Primero de secundaria")
                    },
                    enabled = enabled,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.sectionName,
                    onValueChange = scheduleViewModel::onSectionNameChanged,
                    label = { Text("Sección") },
                    placeholder = { Text("A") },
                    enabled = enabled,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = scheduleViewModel::addSection,
                    enabled = enabled
                ) {
                    Text("Registrar sección")
                }
            }
        }

        item {
            HorizontalDivider()
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Registrar clase",
                    style = MaterialTheme.typography.titleLarge
                )

                if (
                    !state.isLoading &&
                    (state.courses.isEmpty() || state.sections.isEmpty())
                ) {
                    Text(
                        "Registra al menos un curso y una sección para crear el horario."
                    )
                }

                ScheduleSelector(
                    label = "Curso",
                    selectedId = state.selectedCourseId,
                    options = state.courses.map {
                        it.id to it.name
                    },
                    enabled = enabled,
                    onSelect = scheduleViewModel::onCourseSelected
                )

                ScheduleSelector(
                    label = "Grado y sección",
                    selectedId = state.selectedSectionId,
                    options = state.sections.map {
                        it.id to "${it.grade} — ${it.name}"
                    },
                    enabled = enabled,
                    onSelect = scheduleViewModel::onSectionSelected
                )

                ScheduleSelector(
                    label = "Día",
                    selectedId = state.selectedDay.name,
                    options = DayOfWeek.values().map {
                        it.name to dayLabel(it)
                    },
                    enabled = enabled,
                    onSelect = {
                        scheduleViewModel.onDaySelected(
                            DayOfWeek.valueOf(it)
                        )
                    }
                )

                OutlinedTextField(
                    value = state.startTime,
                    onValueChange = scheduleViewModel::onStartTimeChanged,
                    label = { Text("Hora inicial") },
                    placeholder = { Text("08:00") },
                    enabled = enabled,
                    singleLine = true,
                    supportingText = {
                        Text("Formato de 24 horas: HH:mm")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.endTime,
                    onValueChange = scheduleViewModel::onEndTimeChanged,
                    label = { Text("Hora final") },
                    placeholder = { Text("09:00") },
                    enabled = enabled,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = scheduleViewModel::addBlock,
                    enabled = enabled &&
                            state.courses.isNotEmpty() &&
                            state.sections.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (state.isSaving) {
                            "Procesando..."
                        } else {
                            "Guardar clase"
                        }
                    )
                }
            }
        }

        item {
            HorizontalDivider()

            Text(
                text = "Clases registradas",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        if (!state.isLoading && state.blocks.isEmpty()) {
            item {
                Text("Todavía no hay clases registradas.")
            }
        }

        items(
            items = state.blocks,
            key = { it.id }
        ) { block ->
            val course = state.courses.firstOrNull {
                it.id == block.courseId
            }

            val section = state.sections.firstOrNull {
                it.id == block.sectionId
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = course?.name ?: "Curso no disponible",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = section?.let {
                            "${it.grade} — Sección ${it.name}"
                        } ?: "Sección no disponible"
                    )

                    Text(dayLabel(block.day))

                    Text("${block.startTime} – ${block.endTime}")
                }
            }
        }
    }
}

@Composable
private fun ScheduleSelector(
    label: String,
    selectedId: String?,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val selectedLabel = options.firstOrNull {
        it.first == selectedId
    }?.second

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled && options.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    selectedLabel ?: if (options.isEmpty()) {
                        "Sin opciones disponibles"
                    } else {
                        "Seleccionar"
                    }
                )
            }

            DropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.second) },
                        onClick = {
                            onSelect(option.first)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private fun dayLabel(day: DayOfWeek): String {
    return day.getDisplayName(
        TextStyle.FULL,
        Locale.forLanguageTag("es-PE")
    )
}