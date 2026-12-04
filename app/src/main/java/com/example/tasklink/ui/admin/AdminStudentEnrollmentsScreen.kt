package com.example.tasklink.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.tasklink.data.remote.AdminStudentEnrollmentsApi
import com.example.tasklink.data.remote.AdminTeachingAssignmentsApi
import com.example.tasklink.data.remote.RetrofitClient
import com.example.tasklink.data.repository.AdminAccountsApi
import com.example.tasklink.data.repository.RetrofitAdminAccountsRepository
import com.example.tasklink.data.repository.RetrofitAdminStudentEnrollmentsRepository
import com.example.tasklink.data.repository.RetrofitAdminTeachingAssignmentsRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.AdminStudentEnrollmentsViewModel

@Composable
fun AdminStudentEnrollmentsScreen(
    initialSectionId: Long?,
    onBack: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenAssignments: () -> Unit
) {
    val storage = TaskLinkApp.get().storage()
    val factory = remember(storage, initialSectionId) {
        val retrofit = RetrofitClient.build(storage)
        val accountsRepository = RetrofitAdminAccountsRepository(
            retrofit.create(AdminAccountsApi::class.java)
        )
        val catalogRepository = RetrofitAdminTeachingAssignmentsRepository(
            api = retrofit.create(AdminTeachingAssignmentsApi::class.java),
            accountsRepository = accountsRepository
        )
        val repository = RetrofitAdminStudentEnrollmentsRepository(
            api = retrofit.create(AdminStudentEnrollmentsApi::class.java),
            accountsRepository = accountsRepository,
            loadSectionOptions = catalogRepository::loadSections
        )
        AdminStudentEnrollmentsViewModel.factory(repository, initialSectionId)
    }

    val model: AdminStudentEnrollmentsViewModel = viewModel(factory = factory)
    val state by model.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) {
            Text(if (initialSectionId == null) "Volver al inicio" else "Volver a asignaciones")
        }

        PageHeader(
            title = "Matrículas",
            subtitle = "El estudiante verá las tareas que sus docentes publiquen en esta sección."
        )

        when {
            state.isLoading -> {
                CircularProgressIndicator()
                Text("Cargando estudiantes y secciones…")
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
                    label = "Estudiante",
                    options = state.students,
                    selected = state.students.firstOrNull { it.uid == state.studentUid },
                    optionLabel = { it.label },
                    emptyMessage = "No hay estudiantes activos.",
                    enabled = state.canSelect,
                    onSelect = { model.selectStudent(it.uid) }
                )
                if (state.students.isEmpty()) {
                    TextButton(onClick = onOpenAccounts) {
                        Text("Revisar usuarios")
                    }
                }

                AssignmentPicker(
                    label = "Grado y sección",
                    options = state.sections,
                    selected = state.sections.firstOrNull { it.id == state.sectionId },
                    optionLabel = { "${it.grade} · ${it.name} (${it.schoolYear})" },
                    emptyMessage = "Primero registra una sección para poder matricular.",
                    enabled = state.canSelect,
                    onSelect = { model.selectSection(it.id) }
                )
                if (state.sections.isEmpty()) {
                    TextButton(onClick = onOpenAssignments) {
                        Text("Ir a asignaciones")
                    }
                }

                Button(
                    onClick = model::saveEnrollment,
                    enabled = state.canSave,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.isSaving) "Guardando…" else "Guardar matrícula")
                }

                state.saveError?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error)
                }

                if (state.savedEnrollmentId != null) {
                    Text(
                        "Matrícula registrada. Puedes elegir otro estudiante para esta sección.",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
