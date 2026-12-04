package com.example.tasklink.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.data.local.room.TaskLinkDatabase
import com.example.tasklink.data.repository.LocalAcademicCatalogRepository
import com.example.tasklink.data.repository.LocalTaskRepository
import com.example.tasklink.domain.TaskFilter
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.TasksViewModel
import kotlinx.coroutines.launch

@Composable
fun TasksScreen() {
    val applicationContext = LocalContext.current.applicationContext

    val database = remember(applicationContext) {
        TaskLinkDatabase.getInstance(applicationContext)
    }

    val repository = remember(database) {
        LocalTaskRepository(database.taskDao())
    }

    val catalogRepository = remember(database) {
        LocalAcademicCatalogRepository(database)
    }

    val factory = remember(repository, catalogRepository) {
        TasksViewModel.factory(
            repository = repository,
            catalogRepository = catalogRepository
        )
    }

    val tasksViewModel: TasksViewModel = viewModel(
        factory = factory
    )

    val state by tasksViewModel.uiState.collectAsStateWithLifecycle()

    val visibleTasks = state.visibleTasks
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val formEnabled = !state.isSaving && !state.isLoading
    val isEditing = state.editingTaskId != null

    state.pendingDeletion?.let { task ->
        AlertDialog(
            onDismissRequest = tasksViewModel::cancelDeletion,
            title = {
                Text("Eliminar tarea")
            },
            text = {
                Text(
                    "¿Quieres eliminar «${task.title}»? " +
                            "Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = tasksViewModel::confirmDeletion,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(
                        if (state.isSaving) {
                            "Eliminando..."
                        } else {
                            "Eliminar"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = tasksViewModel::cancelDeletion
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    LazyColumn(
        state = listState,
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
                title = "Actividades locales",
                subtitle = "Organiza las actividades que llevas en este dispositivo."
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text(
                    text = "Tus registros se guardan en este dispositivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        item {
            TaskSurface {
                Text(
                    text = if (isEditing) {
                        "Editar actividad"
                    } else {
                        "Nueva actividad"
                    },
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "Selecciona el curso, la sección " +
                            "y la fecha de entrega.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (
                    !state.isLoading &&
                    (state.courses.isEmpty() || state.sections.isEmpty())
                ) {
                    Text(
                        text = "Registra cursos y secciones en Horario " +
                                "antes de guardar una tarea.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TaskCatalogSelector(
                    label = "Curso",
                    selectedId = state.selectedCourseId,
                    options = state.courses.map {
                        it.id to it.name
                    },
                    enabled = formEnabled,
                    error = state.courseError,
                    onSelect = tasksViewModel::onCourseSelected
                )

                TaskCatalogSelector(
                    label = "Grado y sección",
                    selectedId = state.selectedSectionId,
                    options = state.sections.map {
                        it.id to "${it.grade} — ${it.name}"
                    },
                    enabled = formEnabled,
                    error = state.sectionError,
                    onSelect = tasksViewModel::onSectionSelected
                )

                OutlinedTextField(
                    value = state.title,
                    onValueChange = tasksViewModel::onTitleChanged,
                    label = {
                        Text("Título de la actividad")
                    },
                    enabled = formEnabled,
                    singleLine = true,
                    isError = state.titleError != null,
                    supportingText = {
                        state.titleError?.let {
                            Text(it)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.dueDate,
                    onValueChange = tasksViewModel::onDueDateChanged,
                    label = {
                        Text("Fecha de entrega")
                    },
                    placeholder = {
                        Text("AAAA-MM-DD")
                    },
                    enabled = formEnabled,
                    singleLine = true,
                    isError = state.dueDateError != null,
                    supportingText = {
                        Text(
                            state.dueDateError
                                ?: "Formato: año-mes-día."
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = tasksViewModel::addTask,
                    enabled = formEnabled &&
                            state.courses.isNotEmpty() &&
                            state.sections.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        when {
                            state.isSaving -> "Procesando..."
                            isEditing -> "Guardar cambios"
                            else -> "Guardar tarea"
                        }
                    )
                }

                if (isEditing) {
                    TextButton(
                        onClick = tasksViewModel::cancelEditing,
                        enabled = !state.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancelar edición")
                    }
                }
            }
        }

        state.message?.let { message ->
            item {
                TaskSurface {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    TextButton(
                        onClick = tasksViewModel::dismissMessage
                    ) {
                        Text("Cerrar mensaje")
                    }
                }
            }
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Tus actividades",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = if (state.isLoading) {
                        "Cargando actividades..."
                    } else {
                        val count = visibleTasks.size

                        if (count == 1) {
                            "1 actividad en este filtro"
                        } else {
                            "$count actividades en este filtro"
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = TaskFilter.entries.toList(),
                    key = { it.name }
                ) { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = {
                            tasksViewModel.selectFilter(filter)
                        },
                        label = {
                            Text(filter.label)
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        if (state.isLoading) {
            item {
                CircularProgressIndicator()
            }
        } else if (visibleTasks.isEmpty()) {
            item {
                TaskSurface {
                    Text(
                        text = "No hay actividades aquí",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Prueba otro filtro o registra " +
                                "una actividad en el formulario.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(
            items = visibleTasks,
            key = { it.id }
        ) { task ->
            val courseName = if (task.courseId == null) {
                "Sin asignar"
            } else {
                state.courses.firstOrNull {
                    it.id == task.courseId
                }?.name ?: "No disponible"
            }

            val sectionName = if (task.sectionId == null) {
                "Sin asignar"
            } else {
                state.sections.firstOrNull {
                    it.id == task.sectionId
                }?.let {
                    "${it.grade} — ${it.name}"
                } ?: "No disponible"
            }

            TaskSurface {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = courseName,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 6.dp
                        )
                    )
                }

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "Entrega: ${task.dueDate}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Grado y sección: $sectionName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        enabled = formEnabled,
                        onClick = {
                            tasksViewModel.startEditing(task)

                            coroutineScope.launch {
                                listState.animateScrollToItem(0)
                            }
                        }
                    ) {
                        Text("Editar")
                    }

                    TextButton(
                        enabled = !state.isSaving,
                        onClick = {
                            tasksViewModel.requestDeletion(task)
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Eliminar")
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskSurface(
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
private fun TaskCatalogSelector(
    label: String,
    selectedId: String?,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    error: String?,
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
                    text = selectedLabel ?: "Seleccionar"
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

        error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
