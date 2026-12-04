package com.example.tasklink.ui.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.TaskLinkApp
import com.example.tasklink.data.remote.RetrofitClient
import com.example.tasklink.data.repository.StudentTasksApi
import com.example.tasklink.data.repository.StudentTasksRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.StudentTasksViewModel
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.example.tasklink.data.repository.submissionFileName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
@Composable
fun StudentTasksScreen(onBack: () -> Unit) {
    val contentResolver = LocalContext.current.contentResolver
    val factory = remember {
        viewModelFactory {
            initializer {
                val api = RetrofitClient.build(TaskLinkApp.get().storage())
                    .create(StudentTasksApi::class.java)
                StudentTasksViewModel(StudentTasksRepository(api, contentResolver))
            }
        }
    }

    val model: StudentTasksViewModel = viewModel(factory = factory)
    val state by model.uiState.collectAsStateWithLifecycle()
    val submissionDetail by model.submissionDetail.collectAsStateWithLifecycle()

    var selectedTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var comment by rememberSaveable { mutableStateOf("") }
    var attachmentUri by rememberSaveable { mutableStateOf<Uri?>(null) }


    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            attachmentUri = uri
            model.clearSubmitError()
        }
    }

    val attachmentName by produceState<String?>(null, attachmentUri) {
        value = attachmentUri?.let { uri ->
            withContext(Dispatchers.IO) {
                runCatching { submissionFileName(contentResolver, uri) }
                    .getOrDefault("Adjunto seleccionado")
            }
        }
    }
    val selectedTask = state.tasks.firstOrNull { it.id == selectedTaskId }

    LaunchedEffect(selectedTask?.submissionStatus) {
        if (selectedTask?.submissionStatus != null) {
            selectedTaskId = null
            comment = ""
        }
    }

    if (selectedTask != null && selectedTask.submissionStatus == null) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isSubmitting) selectedTaskId = null
            },
            title = { Text("Entregar tarea") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(selectedTask.title)
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Comentario (opcional)") },
                        enabled = !state.isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { attachmentPicker.launch(arrayOf("image/*")) },
                        enabled = !state.isSubmitting
                    ) {
                        Text("Adjuntar foto")
                    }

                    OutlinedButton(
                        onClick = { attachmentPicker.launch(arrayOf("*/*")) },
                        enabled = !state.isSubmitting
                    ) {
                        Text("Adjuntar archivo")
                    }

                    if (attachmentUri != null) {
                        Text(attachmentName ?: "Adjunto seleccionado")
                        TextButton(
                            onClick = {
                                attachmentUri = null
                                model.clearSubmitError()
                            },
                            enabled = !state.isSubmitting
                        ) {
                            Text("Quitar adjunto")
                        }
                    }
                    state.submitError?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { model.submitTask(selectedTask.id, comment, attachmentUri) },                    enabled = !state.isSubmitting
                ) {
                    Text(if (state.isSubmitting) "Entregando…" else "Confirmar entrega")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { selectedTaskId = null },
                    enabled = !state.isSubmitting
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    submissionDetail?.let { detailState ->
        val detail = detailState.detail
        val taskTitle = state.tasks.firstOrNull { it.id == detailState.taskId }?.title

        AlertDialog(
            onDismissRequest = model::closeSubmissionDetail,
            title = { Text("Detalle de la entrega") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    taskTitle?.let { Text(it, style = MaterialTheme.typography.titleMedium) }

                    when {
                        detailState.isLoading -> CircularProgressIndicator()

                        detail != null -> {
                            val statusLabel = when (detail.status) {
                                "ENTREGADA" -> "Entregada"
                                "ENTREGADA_TARDE" -> "Entregada tarde"
                                else -> detail.status
                            }

                            Text(statusLabel, color = MaterialTheme.colorScheme.primary)
                            Text("Fecha y hora de entrega: ${formatSubmissionDate(detail.submittedAt)}")
                            Text("Comentario: ${detail.comment.ifBlank { "Sin comentario" }}")
                            Text("Adjunto: ${detail.attachmentName ?: "Sin archivo adjunto"}")
                        }

                        else -> {
                            Text(
                                detailState.error.orEmpty(),
                                color = MaterialTheme.colorScheme.error
                            )
                            TextButton(onClick = {
                                model.openSubmissionDetail(detailState.taskId)
                            }) {
                                Text("Reintentar")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = model::closeSubmissionDetail) {
                    Text("Cerrar")
                }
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
                Text("Volver a mi sección")
            }
            PageHeader("Tareas de mi sección", "Consulta las tareas publicadas por tus docentes.")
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

            state.tasks.isEmpty() -> item {
                Text("Todavía no hay tareas publicadas para tus secciones.")
            }

            else -> items(state.tasks, key = { it.id }) { task ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                        Text(task.courseName)
                        Text("Grado ${task.grade} · Sección ${task.sectionName} (${task.schoolYear})")
                        Text("Fecha límite: ${task.dueDate}")

                        if (task.description.isNotBlank()) {
                            Text(task.description)
                        }

                        when (task.submissionStatus) {
                            null -> OutlinedButton(
                                enabled = !state.isSubmitting,
                                onClick = {
                                    model.clearSubmitError()
                                    comment = ""
                                    attachmentUri = null
                                    selectedTaskId = task.id
                                }
                            ) {
                                Text("Entregar")
                            }



                            "ENTREGADA" -> Text(
                                "Entregada",
                                color = MaterialTheme.colorScheme.primary
                            )

                            "ENTREGADA_TARDE" -> Text(
                                "Entregada tarde",
                                color = MaterialTheme.colorScheme.primary
                            )

                            else -> Text("Estado de entrega: ${task.submissionStatus}")
                        }
                        if (task.submissionStatus != null) {
                            TextButton(onClick = { model.openSubmissionDetail(task.id) }) {
                                Text("Ver entrega")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSubmissionDate(value: String): String =
    runCatching {
        Instant.parse(value)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
    }.getOrDefault(value)