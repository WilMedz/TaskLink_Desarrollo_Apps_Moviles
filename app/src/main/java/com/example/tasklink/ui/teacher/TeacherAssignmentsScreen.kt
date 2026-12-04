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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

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
    var selectedAssignmentId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(state.publishedTaskId) {
        if (state.publishedTaskId != null) selectedAssignmentId = null
    }

    state.assignments.firstOrNull { it.assignmentId == selectedAssignmentId }?.let { assignment ->
        PublishTaskDialog(
            courseAndSection = "${assignment.courseName} · ${assignment.grade} · " +
                    "Sección ${assignment.sectionName} (${assignment.schoolYear})",
            isPublishing = state.isPublishing,
            error = state.publishError,
            onDismiss = { selectedAssignmentId = null },
            onPublish = { title, description, dueDate ->
                coursesViewModel.publishTask(assignment.assignmentId, title, description, dueDate)
            }
        )
    }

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
            if (state.publishedTaskId != null) {
                Text("Tarea publicada.", color = MaterialTheme.colorScheme.primary)
            }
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
                        OutlinedButton(
                            enabled = !state.isPublishing,
                            onClick = {
                                coursesViewModel.clearPublicationFeedback()
                                selectedAssignmentId = assignment.assignmentId
                            }
                        ) {
                            Text("Publicar tarea")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublishTaskDialog(
    courseAndSection: String,
    isPublishing: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onPublish: (String, String, String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
        title = { Text("Publicar tarea") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(courseAndSection)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    minLines = 2,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Fecha límite") },
                    supportingText = { Text("Formato AAAA-MM-DD") },
                    singleLine = true,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPublish(title, description, dueDate) },
                enabled = !isPublishing
            ) {
                Text(if (isPublishing) "Publicando…" else "Publicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isPublishing) {
                Text("Cancelar")
            }
        }
    )
}

