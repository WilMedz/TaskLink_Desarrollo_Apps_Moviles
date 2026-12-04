package com.example.tasklink.ui.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.TaskLinkApp
import com.example.tasklink.data.remote.RetrofitClient
import com.example.tasklink.data.repository.StudentSectionsApi
import com.example.tasklink.data.repository.StudentSectionsRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.StudentSectionsViewModel

@Composable
fun StudentSectionsScreen(
    onBack: () -> Unit,
    onOpenTasks: () -> Unit
) {
    val storage = TaskLinkApp.get().storage()
    val factory = remember(storage) {
        val api = RetrofitClient.build(storage)
            .create(StudentSectionsApi::class.java)

        StudentSectionsViewModel.factory(StudentSectionsRepository(api))
    }

    val model: StudentSectionsViewModel = viewModel(factory = factory)
    val state by model.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(onClick = onBack) {
                Text("Volver al inicio")
            }
            PageHeader(
                title = "Mi sección",
                subtitle = "Consulta las secciones en las que estás matriculado."
            )
        }

        when {
            state.isLoading -> item {
                CircularProgressIndicator()
            }

            state.error != null -> item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = model::load) {
                        Text("Reintentar")
                    }
                }
            }

            state.sections.isEmpty() -> item {
                Text("Todavía no tienes una sección asignada. Solicita tu matrícula a administración.")
            }

            else -> {
                items(state.sections, key = { it.id }) { section ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Grado ${section.grade} · Sección ${section.name}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("Año escolar ${section.schoolYear}")
                        }
                    }
                }
                item {
                    Button(onClick = onOpenTasks) { Text("Ver tareas de mi sección") }
                }
            }
        }
    }
}
