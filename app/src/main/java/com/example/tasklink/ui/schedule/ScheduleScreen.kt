package com.example.tasklink.ui.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.ScheduleViewModel
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 24.dp,
            end = 20.dp,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            PageHeader(
                title = "Horario local",
                subtitle = "Organiza tus cursos, secciones y clases."
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Tu organización académica",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Los registros actuales se guardan " +
                                "en este dispositivo.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (!state.isLoading) {
                        Text(
                            text = "${state.courses.size} cursos · " +
                                    "${state.sections.size} secciones · " +
                                    "${state.blocks.size} clases",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        if (state.isLoading) {
            item {
                CircularProgressIndicator()
            }
        }

        state.message?.let { message ->
            item {
                ScheduleSurface {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    TextButton(
                        onClick = scheduleViewModel::dismissMessage
                    ) {
                        Text("Cerrar mensaje")
                    }
                }
            }
        }

        item {
            ScheduleSurface {
                ScheduleFormHeader(
                    step = "01",
                    title = "Registra un curso",
                    description = "Agrega una asignatura a tu catálogo."
                )

                ScheduleField(
                    value = state.courseName,
                    onValueChange = scheduleViewModel::onCourseNameChanged,
                    label = "Nombre del curso",
                    enabled = enabled
                )

                Button(
                    onClick = scheduleViewModel::addCourse,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Registrar curso")
                }
            }
        }

        item {
            ScheduleSurface {
                ScheduleFormHeader(
                    step = "02",
                    title = "Registra una sección",
                    description = "Define el grado y la sección."
                )

                ScheduleField(
                    value = state.grade,
                    onValueChange = scheduleViewModel::onGradeChanged,
                    label = "Grado y nivel",
                    placeholder = "Primero de secundaria",
                    enabled = enabled
                )

                ScheduleField(
                    value = state.sectionName,
                    onValueChange = scheduleViewModel::onSectionNameChanged,
                    label = "Sección",
                    placeholder = "A",
                    enabled = enabled
                )

                Button(
                    onClick = scheduleViewModel::addSection,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Registrar sección")
                }
            }
        }

        item {
            ScheduleSurface {
                ScheduleFormHeader(
                    step = "03",
                    title = "Programa una clase",
                    description = "Selecciona el curso, el día y las horas."
                )

                if (
                    !state.isLoading &&
                    (state.courses.isEmpty() || state.sections.isEmpty())
                ) {
                    Text(
                        text = "Registra al menos un curso y una sección " +
                                "antes de guardar una clase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    label = "Día de la semana",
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

                ScheduleField(
                    value = state.startTime,
                    onValueChange = scheduleViewModel::onStartTimeChanged,
                    label = "Hora inicial",
                    placeholder = "08:00",
                    enabled = enabled
                )

                ScheduleField(
                    value = state.endTime,
                    onValueChange = scheduleViewModel::onEndTimeChanged,
                    label = "Hora final",
                    placeholder = "09:00",
                    enabled = enabled
                )

                Text(
                    text = "Utiliza el formato de 24 horas: HH:mm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = scheduleViewModel::addBlock,
                    enabled = enabled &&
                            state.courses.isNotEmpty() &&
                            state.sections.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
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
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Clases registradas",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "Consulta los bloques de tu horario.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!state.isLoading && state.blocks.isEmpty()) {
            item {
                ScheduleSurface {
                    Text(
                        text = "Tu horario está por comenzar",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Registra una clase para verla aquí.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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

            ScheduleSurface {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = dayLabel(block.day),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 6.dp
                        )
                    )
                }

                Text(
                    text = course?.name ?: "Curso no disponible",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = section?.let {
                        "${it.grade} — Sección ${it.name}"
                    } ?: "Sección no disponible",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "${block.startTime} – ${block.endTime}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ScheduleSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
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
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
private fun ScheduleFormHeader(
    step: String,
    title: String,
    description: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "PASO $step",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ScheduleField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    placeholder: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(label)
        },
        placeholder = {
            Text(placeholder)
        },
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ScheduleSelector(
    label: String,
    selectedId: String?,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    val selectedLabel = options.firstOrNull {
        it.first == selectedId
    }?.second

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )

        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    expanded = true
                },
                enabled = enabled && options.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = selectedLabel ?: if (options.isEmpty()) {
                        "Sin opciones disponibles"
                    } else {
                        "Seleccionar"
                    }
                )
            }

            DropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = {
                    expanded = false
                }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(option.second)
                        },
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
