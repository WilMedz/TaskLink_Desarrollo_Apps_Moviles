package com.example.tasklink.ui.teacher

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.example.tasklink.data.repository.TeacherAssignment
import com.example.tasklink.data.repository.TeacherAssignmentsApi
import com.example.tasklink.data.repository.TeacherAssignmentsRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.util.formatAcademicDate
import com.example.tasklink.viewmodel.TeacherAssignmentsUiState
import com.example.tasklink.viewmodel.TeacherAssignmentsViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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

    val model: TeacherAssignmentsViewModel = viewModel(factory = factory)
    val state by model.uiState.collectAsStateWithLifecycle()
    var selectedAssignmentId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedAssignment = state.assignments.firstOrNull { it.assignmentId == selectedAssignmentId }

    if (selectedAssignment != null) {
        TeacherCourseScreen(
            assignment = selectedAssignment,
            state = state,
            model = model,
            onBack = { selectedAssignmentId = null }
        )
        return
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
            PageHeader("Mis cursos", "Abre un curso para publicar o consultar sus tareas.")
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

            state.assignments.isEmpty() -> item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pide a administración que te asigne un curso y una sección para publicar tareas.")
                    OutlinedButton(onClick = model::load) {
                        Text("Actualizar mis cursos")
                    }
                }
            }

            else -> items(state.assignments, key = { it.assignmentId }) { assignment ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(assignment.courseName, style = MaterialTheme.typography.titleMedium)
                        Text(assignment.sectionLabel())
                        OutlinedButton(onClick = { selectedAssignmentId = assignment.assignmentId }) {
                            Text("Abrir curso")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherCourseScreen(
    assignment: TeacherAssignment,
    state: TeacherAssignmentsUiState,
    model: TeacherAssignmentsViewModel,
    onBack: () -> Unit
) {
    var showPublish by rememberSaveable(assignment.assignmentId) { mutableStateOf(false) }
    var selectedTaskId by rememberSaveable(assignment.assignmentId) { mutableStateOf<Long?>(null) }
    val course = state.course?.takeIf { it.assignmentId == assignment.assignmentId }
    val canPublish = course != null && !course.isLoading && !state.isPublishing

    LaunchedEffect(assignment.assignmentId) {
        model.loadPublishedTasks(assignment.assignmentId)
    }
    LaunchedEffect(state.publishedTaskId) {
        if (state.publishedTaskId != null) showPublish = false
    }

    val selectedTask = course?.tasks?.firstOrNull { it.id == selectedTaskId }
    if (selectedTask != null) {
        TeacherTaskSubmissionsScreen(selectedTask, onBack = { selectedTaskId = null })
        return
    }

    BackHandler(enabled = !showPublish, onBack = onBack)

    if (showPublish) {
        PublishTaskDialog(
            courseAndSection = "${assignment.courseName}\n${assignment.sectionLabel()}",
            isPublishing = state.isPublishing,
            error = state.publishError,
            onDismiss = { showPublish = false },
            onPublish = { title, description, dueDate ->
                model.publishTask(assignment.assignmentId, title, description, dueDate)
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onBack) {
                    Text("Volver a mis cursos")
                }
                PageHeader(assignment.courseName, assignment.sectionLabel())
                Button(
                    enabled = canPublish,
                    onClick = {
                        model.clearPublicationFeedback()
                        showPublish = true
                    }
                ) {
                    Text("Publicar tarea")
                }
                if (state.publishedTaskId != null) {
                    Text(
                        "Tarea publicada. Ya aparece en Tareas para los estudiantes de esta sección.",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text("Tareas publicadas", style = MaterialTheme.typography.titleLarge)
            }
        }

        when {
            course == null || course.isLoading -> item {
                CircularProgressIndicator()
            }

            course.error != null -> item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(course.error, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { model.loadPublishedTasks(assignment.assignmentId) }) {
                        Text("Reintentar")
                    }
                }
            }

            course.tasks.isEmpty() -> item {
                Text("Todavía no hay tareas. Usa Publicar tarea para compartir la primera con esta sección.")
            }
        }

        items(course?.tasks.orEmpty(), key = { it.id }) { task ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                    Text("Fecha límite: ${formatAcademicDate(task.dueDate)}")
                    if (task.description.isNotBlank()) Text(task.description)
                    OutlinedButton(onClick = { selectedTaskId = task.id }) {
                        Text("Ver entregas")
                    }
                }
            }
        }
    }
}

private fun TeacherAssignment.sectionLabel(): String =
    "Grado $grade · Sección $sectionName ($schoolYear)"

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
    var dueDate by rememberSaveable { mutableStateOf<String?>(null) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }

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
                    label = { Text("Instrucciones (opcional)") },
                    minLines = 2,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )
                dueDate?.let { Text("Fecha límite: ${formatAcademicDate(it)}") }
                OutlinedButton(onClick = { showCalendar = true }, enabled = !isPublishing) {
                    Text(if (dueDate == null) "Elegir fecha límite" else "Cambiar fecha")
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { dueDate?.let { onPublish(title, description, it) } },
                enabled = !isPublishing && title.isNotBlank() && dueDate != null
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

    if (showCalendar) {
        DeadlinePicker(
            selectedDate = dueDate,
            onDismiss = { showCalendar = false },
            onConfirm = {
                dueDate = it
                showCalendar = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeadlinePicker(
    selectedDate: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val today = LocalDate.now()
    val firstAllowedDate = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val availableDates = remember(firstAllowedDate) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis >= firstAllowedDate

            override fun isSelectableYear(year: Int): Boolean = year >= today.year
        }
    }
    val selectedMillis = selectedDate?.let {
        LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }?.takeIf { it >= firstAllowedDate }

    val state = rememberDatePickerState(
        initialSelectedDateMillis = selectedMillis,
        initialDisplayedMonthMillis = selectedMillis ?: firstAllowedDate,
        selectableDates = availableDates
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis?.let(availableDates::isSelectableDate) == true,
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC).toLocalDate()
                        onConfirm(date.toString())
                    }
                }
            ) {
                Text("Confirmar fecha")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    ) {
        DatePicker(state = state, showModeToggle = false)
    }
}
