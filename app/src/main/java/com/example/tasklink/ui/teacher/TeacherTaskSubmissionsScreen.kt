package com.example.tasklink.ui.teacher

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.TaskLinkApp
import com.example.tasklink.data.remote.RetrofitClient
import com.example.tasklink.data.repository.PublishedTeacherTask
import com.example.tasklink.data.repository.TeacherTaskSubmission
import com.example.tasklink.data.repository.TeacherTaskSubmissionsApi
import com.example.tasklink.data.repository.TeacherTaskSubmissionsRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.util.formatSubmissionDate
import com.example.tasklink.viewmodel.TeacherTaskSubmissionsViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

@Composable
internal fun TeacherTaskSubmissionsScreen(task: PublishedTeacherTask, onBack: () -> Unit) {
    val context = LocalContext.current
    val application = TaskLinkApp.get()
    val repository = remember(application) {
        val api = RetrofitClient.build(application.storage())
            .create(TeacherTaskSubmissionsApi::class.java)
        TeacherTaskSubmissionsRepository(api, application)
    }
    val factory = remember(task.id, repository) {
        viewModelFactory { initializer { TeacherTaskSubmissionsViewModel(task.id, repository) } }
    }
    val model: TeacherTaskSubmissionsViewModel = viewModel(key = "teacher-review-${task.id}", factory = factory)
    val state by model.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var gradingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openingId by remember { mutableStateOf<Long?>(null) }
    var attachmentError by remember { mutableStateOf<Pair<Long, String>?>(null) }

    LaunchedEffect(task.id) { model.load() }
    LaunchedEffect(state.savedSubmissionId) {
        if (state.savedSubmissionId == gradingId) gradingId = null
    }

    val selected = state.submissions.firstOrNull { it.id == gradingId }
    BackHandler(enabled = selected == null, onBack = onBack)

    selected?.let { submission ->
        GradeSubmissionDialog(
            submission = submission,
            isSaving = state.isSaving,
            error = state.gradeError,
            onClose = { gradingId = null },
            onSave = { grade, feedback -> model.grade(submission.id, grade, feedback) }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onBack) { Text("Volver al curso") }
                PageHeader("Entregas", task.title)
                TextButton(onClick = model::load, enabled = !state.isLoading && !state.isSaving) {
                    Text("Actualizar entregas")
                }
                if (state.savedSubmissionId != null) {
                    Text(
                        "Calificación guardada. El estudiante ya puede verla en su entrega.",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        when {
            state.isLoading -> item { CircularProgressIndicator() }
            state.loadError != null -> item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.loadError.orEmpty(), color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = model::load) { Text("Reintentar") }
                }
            }
            state.submissions.isEmpty() -> item {
                Text("Todavía no hay entregas para esta tarea.")
            }
            else -> items(state.submissions, key = { it.id }) { submission ->
                val attachmentName = submission.attachmentName
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(submission.studentName, style = MaterialTheme.typography.titleMedium)
                        val status = if (submission.status == "ENTREGADA_TARDE") "Entregada tarde" else "Entregada"
                        Text("$status · ${formatSubmissionDate(submission.submittedAt)}")
                        if (submission.comment.isNotBlank()) Text("Comentario: ${submission.comment}")
                        if (attachmentName != null) {
                            Text(attachmentName)
                            OutlinedButton(
                                enabled = openingId == null,
                                onClick = {
                                    openingId = submission.id
                                    attachmentError = null
                                    scope.launch {
                                        try {
                                            val attachment = repository.download(task.id, submission.id, attachmentName)
                                            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(attachment.uri, attachment.mimeType)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            })
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: Exception) {
                                            val message = when {
                                                error is ActivityNotFoundException ->
                                                    "El celular necesita una aplicación para abrir este tipo de archivo."
                                                error is HttpException && error.code() == 404 ->
                                                    "El adjunto ya no está disponible."
                                                else -> "No se pudo abrir el adjunto. Intenta otra vez."
                                            }
                                            attachmentError = submission.id to message
                                        } finally {
                                            openingId = null
                                        }
                                    }
                                }
                            ) {
                                Text(if (openingId == submission.id) "Abriendo…" else "Abrir adjunto")
                            }
                            attachmentError?.takeIf { it.first == submission.id }?.let {
                                Text(it.second, color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            Text("Sin archivo adjunto")
                        }

                        val grade = submission.grade
                        Text(if (grade == null) "Pendiente de calificación" else "Calificación: $grade / 20")
                        submission.feedback?.takeIf { it.isNotBlank() }?.let { Text("Retroalimentación: $it") }
                        Button(
                            enabled = !state.isSaving,
                            onClick = {
                                model.clearGradeFeedback()
                                gradingId = submission.id
                            }
                        ) {
                            Text(if (grade == null) "Calificar" else "Editar calificación")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeSubmissionDialog(
    submission: TeacherTaskSubmission,
    isSaving: Boolean,
    error: String?,
    onClose: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    var gradeText by rememberSaveable(submission.id) { mutableStateOf(submission.grade?.toString().orEmpty()) }
    var feedback by rememberSaveable(submission.id) { mutableStateOf(submission.feedback.orEmpty()) }
    val grade = gradeText.toIntOrNull()?.takeIf { it in 0..20 }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onClose() },
        title = { Text("Calificar entrega") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(submission.studentName)
                OutlinedTextField(
                    value = gradeText,
                    onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) gradeText = it },
                    label = { Text("Nota de 0 a 20") },
                    isError = gradeText.isNotEmpty() && grade == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = feedback,
                    onValueChange = { if (it.length <= 1000) feedback = it },
                    label = { Text("Retroalimentación (opcional)") },
                    minLines = 2,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { grade?.let { onSave(it, feedback) } },
                enabled = grade != null && !isSaving
            ) {
                Text(if (isSaving) "Guardando…" else "Guardar calificación")
            }
        },
        dismissButton = {
            TextButton(onClick = onClose, enabled = !isSaving) { Text("Cancelar") }
        }
    )
}
