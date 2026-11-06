package com.example.tasklink.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.data.local.room.TaskLinkDatabase
import com.example.tasklink.data.repository.LocalTaskRepository
import com.example.tasklink.domain.TaskFilter
import com.example.tasklink.viewmodel.TasksViewModel
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@Composable
fun TasksScreen() {
    val applicationContext = LocalContext.current.applicationContext

    val repository = remember(applicationContext) {
        LocalTaskRepository(
            TaskLinkDatabase
                .getInstance(applicationContext)
                .taskDao()
        )
    }

    val factory = remember(repository) {
        TasksViewModel.factory(repository)
    }

    val tasksViewModel: TasksViewModel = viewModel(
        factory = factory
    )

    val state by tasksViewModel.uiState.collectAsStateWithLifecycle()
    val visibleTasks = state.visibleTasks
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    state.pendingDeletion?.let { task ->
        AlertDialog(
            onDismissRequest = {
                tasksViewModel.cancelDeletion()
            },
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
                    onClick = {
                        tasksViewModel.confirmDeletion()
                    }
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
                    onClick = {
                        tasksViewModel.cancelDeletion()
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    LazyColumn(
        state=listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Tareas",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 24.dp)
            )
        }

        item {
            Text("Almacenamiento local en este dispositivo.")
        }

        item {
            OutlinedTextField(
                value = state.title,
                onValueChange = tasksViewModel::onTitleChanged,
                label = { Text("Título") },
                enabled = !state.isSaving,
                singleLine = true,
                isError = state.titleError != null,
                supportingText = {
                    state.titleError?.let { error ->
                        Text(error)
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
                enabled = !state.isSaving,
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
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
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
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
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
                    TextButton(
                        enabled = !state.isSaving,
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
                        }
                    ) {
                        Text("Eliminar")
                    }
                }
            }
        }
    }
}