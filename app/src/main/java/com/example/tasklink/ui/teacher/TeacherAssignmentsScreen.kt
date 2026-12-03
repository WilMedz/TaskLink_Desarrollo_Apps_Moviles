package com.example.tasklink.ui.teacher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.TaskLinkApp
import com.example.tasklink.data.remote.RetrofitClient
import com.example.tasklink.data.repository.TeacherAssignmentsApi
import com.example.tasklink.data.repository.TeacherAssignmentsRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.TeacherAssignmentsViewModel

@Composable
fun TeacherAssignmentsScreen(onBack: () -> Unit) {
    val factory = remember {
        viewModelFactory {
            initializer {
                val api = RetrofitClient.build(TaskLinkApp.get().storage())
                    .create(TeacherAssignmentsApi::class.java)

                TeacherAssignmentsViewModel(TeacherAssignmentsRepository(api))
            }
        }
    }

    val coursesViewModel: TeacherAssignmentsViewModel = viewModel(factory = factory)
    val state by coursesViewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(onClick = onBack) {
                Text("Volver al inicio")
            }
            PageHeader("Mis cursos", "Consulta tus cursos y secciones asignados.")
        }

        when {
            state.isLoading -> item {
                CircularProgressIndicator()
            }

            state.error != null -> item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = coursesViewModel::load) {
                        Text("Reintentar")
                    }
                }
            }

            state.assignments.isEmpty() -> item {
                Text("Todavía no tienes cursos asignados.")
            }

            else -> items(state.assignments, key = { it.assignmentId }) { assignment ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(assignment.courseName, style = MaterialTheme.typography.titleMedium)
                        Text("${assignment.grade} · Sección ${assignment.sectionName}")
                        Text("Año escolar ${assignment.schoolYear}")
                    }
                }
            }
        }
    }
}