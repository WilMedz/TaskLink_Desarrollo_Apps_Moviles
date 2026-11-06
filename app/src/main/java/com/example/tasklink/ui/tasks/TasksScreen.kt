package com.example.tasklink.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.viewmodel.TasksViewModel

@Composable
fun TasksScreen(
    tasksViewModel: TasksViewModel = viewModel()
) {
    val state by tasksViewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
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
            Text(
                text = "Prototipo: por ahora los registros son temporales."
            )
        }

        item {
            OutlinedTextField(
                value = state.title,
                onValueChange = tasksViewModel::onTitleChanged,
                label = { Text("Título") },
                singleLine = true,
                isError = state.titleError != null,
                supportingText = {
                    state.titleError?.let { Text(it) }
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
                singleLine = true,
                isError = state.dueDateError != null,
                supportingText = {
                    Text(
                        state.dueDateError
                            ?: "Formato: año-mes-día, ej. 2026-12-15."
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Button(
                onClick = tasksViewModel::addTask,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Agregar tarea temporal")
            }
        }

        if (state.tasks.isEmpty()) {
            item {
                Text("Todavía no hay tareas registradas.")
            }
        }

        items(
            items = state.tasks,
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
                }
            }
        }
    }
}