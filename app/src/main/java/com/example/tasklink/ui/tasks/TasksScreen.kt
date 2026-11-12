package com.example.tasklink.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.tasklink.viewmodel.TasksViewModel
import kotlinx.coroutines.launch
import com.example.tasklink.ui.components.PageHeader
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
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
                    onClick = tasksViewModel::confirmDeletion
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
            start = 24.dp,
            top = 24.dp,
            end = 24.dp,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PageHeader(
                title = "Tareas",
                subtitle = "Organiza actividades por curso, sección y fecha.",
            )
        }

        item {
            Text(
                text = "Almacenamiento local en este dispositivo.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (
            !state.isLoading &&
            (state.courses.isEmpty() || state.sections.isEmpty())
        ) {
            item {
                Text(
                    "Registra cursos y secciones en Horario " +
                            "antes de guardar una tarea."
                )
            }
        }

        item {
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
        }

        item {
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
        }

        item {
            OutlinedTextField(
                value = state.title,
                onValueChange = tasksViewModel::onTitleChanged,
                label = { Text("Título") },
                enabled = formEnabled,
                singleLine = true,
                isError = state.titleError != null,
                supportingText = {
                    state.titleError?.let {
                        Text(it)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = state.dueDate,
                onValueChange = tasksViewModel::onDueDateChanged,
                label = { Text("Fecha de vencimiento") },
                placeholder = { Text("AAAA-MM-DD") },
                enabled = formEnabled,
                singleLine = true,
                isError = state.dueDateError != null,
                supportingText = {
                    Text(
                        state.dueDateError
                            ?: "Formato: año-mes-día."
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Button(
                onClick = tasksViewModel::addTask,
                enabled = formEnabled &&
                        state.courses.isNotEmpty() &&
                        state.sections.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    when {
                        state.isSaving -> "Procesando..."
                        state.editingTaskId != null -> "Guardar cambios"
                        else -> "Guardar tarea"
                    }
                )
            }
        }

        if (state.editingTaskId != null) {
            item {
                Text("Estás editando una tarea existente.")

                TextButton(
                    onClick = tasksViewModel::cancelEditing,
                    enabled = !state.isSaving
                ) {
                    Text("Cancelar edición")
                }
            }
        }

        state.message?.let { message ->
            item {
                Column {
                    Text(message)

                    TextButton(
                        onClick = tasksViewModel::dismissMessage
                    ) {
                        Text("Cerrar mensaje")
                    }
                }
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
                        }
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
                Text("No hay tareas para este filtro.")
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

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom =4.dp),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                ),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 0.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text("Vence: ${task.dueDate}")
                    Text("Curso: $courseName")
                    Text("Grado y sección: $sectionName")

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
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            onClick = {
                                tasksViewModel.requestDeletion(task)
                            }
                        ) {
                            Text("Eliminar")
                        }
                    }
                }
            }
        }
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
                Text(selectedLabel ?: "Seleccionar")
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

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}