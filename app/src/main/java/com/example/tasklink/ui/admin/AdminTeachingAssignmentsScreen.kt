package com.example.tasklink.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.TaskLinkApp
import com.example.tasklink.data.remote.AdminTeachingAssignmentsApi
import com.example.tasklink.data.remote.RetrofitClient
import com.example.tasklink.data.repository.AdminAccountsApi
import com.example.tasklink.data.repository.RetrofitAdminAccountsRepository
import com.example.tasklink.data.repository.RetrofitAdminTeachingAssignmentsRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.AdminTeachingAssignmentsViewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardType

@Composable
fun AdminTeachingAssignmentsScreen(
    onBack: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenEnrollments: (Long) -> Unit
) {
    val storage = TaskLinkApp.get().storage()
    val factory = remember(storage) {
        val retrofit = RetrofitClient.build(storage)
        val accountsRepository = RetrofitAdminAccountsRepository(
            retrofit.create(AdminAccountsApi::class.java)
        )
        val repository = RetrofitAdminTeachingAssignmentsRepository(
            api = retrofit.create(AdminTeachingAssignmentsApi::class.java),
            accountsRepository = accountsRepository
        )
        AdminTeachingAssignmentsViewModel.factory(repository)
    }

    val model: AdminTeachingAssignmentsViewModel = viewModel(factory = factory)
    val state by model.uiState.collectAsStateWithLifecycle()

    var catalogForm by rememberSaveable { mutableStateOf<CatalogForm?>(null) }

    LaunchedEffect(state.catalogMessage) {
        if (state.catalogMessage != null) {
            catalogForm = null
        }
    }

    catalogForm?.let { form ->
        CatalogCreationDialog(
            form = form,
            isSaving = state.isCreatingCatalogItem,
            error = state.catalogError,
            onDismiss = { catalogForm = null },
            onSubmit = { name, year, grade ->
                when (form) {
                    CatalogForm.COURSE -> model.createCourse(name)
                    CatalogForm.SECTION -> {
                        if (year != null) model.createSection(year, grade, name)
                    }
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("Volver al inicio")
        }

        PageHeader(
            title = "Asignaciones docentes",
            subtitle = "Elige o crea un curso y una sección, y asígnalos a un docente activo."
        )

        state.catalogMessage?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.primary)
        }

        when {
            state.isLoading -> {
                CircularProgressIndicator()
                Text("Cargando docentes, cursos y secciones…")
            }

            state.loadError != null -> {
                Text(
                    text = state.loadError.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )
                OutlinedButton(onClick = model::loadOptions) {
                    Text("Volver a cargar")
                }
            }

            else -> {
                AssignmentPicker(
                    label = "Docente",
                    options = state.teachers,
                    selected = state.teachers.firstOrNull { it.uid == state.teacherUid },
                    optionLabel = { it.label },
                    emptyMessage = "No hay docentes activos.",
                    enabled = state.canSelect,
                    onSelect = { model.selectTeacher(it.uid) }
                )
                if (state.teachers.isEmpty()) {
                    TextButton(onClick = onOpenAccounts) {
                        Text("Revisar usuarios")
                    }
                }
                AssignmentPicker(
                    label = "Curso",
                    options = state.courses,
                    selected = state.courses.firstOrNull { it.id == state.courseId },
                    optionLabel = { it.name },
                    emptyMessage = "No hay cursos registrados.",
                    enabled = state.canSelect,
                    onSelect = { model.selectCourse(it.id) }
                )
                TextButton(
                    enabled = state.canSelect,
                    onClick = {
                        model.clearCatalogFeedback()
                        catalogForm = CatalogForm.COURSE
                    }
                ) {
                    Text("Crear curso")
                }

                AssignmentPicker(
                    label = "Grado y sección",
                    options = state.sections,
                    selected = state.sections.firstOrNull { it.id == state.sectionId },
                    optionLabel = { "${it.grade} · ${it.name} (${it.schoolYear})" },
                    emptyMessage = "No hay secciones registradas.",
                    enabled = state.canSelect,
                    onSelect = { model.selectSection(it.id) }
                )

                TextButton(
                    enabled = state.canSelect,
                    onClick = {
                        model.clearCatalogFeedback()
                        catalogForm = CatalogForm.SECTION
                    }
                ) {
                    Text("Crear sección")
                }

                Button(
                    onClick = model::saveAssignment,
                    enabled = state.canSave,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.isSaving) "Guardando…" else "Guardar asignación")
                }

                state.saveError?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error)
                }

                val savedSectionId = state.savedSectionId
                if (state.savedAssignmentId != null && savedSectionId != null) {
                    Text(
                        text = "Asignación guardada. El docente ya puede abrir el curso en Mis cursos.",
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = { onOpenEnrollments(savedSectionId) },
                        enabled = state.canSelect
                    ) {
                        Text("Matricular en esta sección")
                    }
                }
            }
        }
    }
}


@Composable
internal fun <T : Any> AssignmentPicker(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    emptyMessage: String,
    enabled: Boolean,
    onSelect: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        OutlinedButton(
            onClick = { open = true },
            enabled = enabled && options.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(selected?.let(optionLabel) ?: "Seleccionar $label")
        }

        if (options.isEmpty()) {
            Text(emptyMessage, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (open && enabled) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(options) { option ->
                        TextButton(
                            onClick = {
                                open = false
                                onSelect(option)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(optionLabel(option))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

private enum class CatalogForm {
    COURSE, SECTION
}

@Composable
private fun CatalogCreationDialog(
    form: CatalogForm,
    isSaving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (name: String, year: Int?, grade: String) -> Unit
) {
    val isSection = form == CatalogForm.SECTION
    var name by rememberSaveable(form) { mutableStateOf("") }
    var grade by rememberSaveable(form) { mutableStateOf("") }
    var schoolYear by rememberSaveable(form) { mutableStateOf("") }

    val year = schoolYear.trim().toIntOrNull()
    val isValid = name.isNotBlank() &&
            (!isSection || (year != null && year > 0 && grade.isNotBlank()))

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(if (isSection) "Crear sección" else "Crear curso") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isSection) {
                    OutlinedTextField(
                        value = schoolYear,
                        onValueChange = { schoolYear = it },
                        label = { Text("Año escolar") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !isSaving,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = grade,
                        onValueChange = { grade = it },
                        label = { Text("Grado") },
                        enabled = !isSaving,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isSection) "Sección" else "Nombre del curso") },
                    enabled = !isSaving,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name.trim(), year, grade.trim()) },
                enabled = isValid && !isSaving
            ) {
                Text(if (isSaving) "Guardando…" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar")
            }
        }
    )
}
