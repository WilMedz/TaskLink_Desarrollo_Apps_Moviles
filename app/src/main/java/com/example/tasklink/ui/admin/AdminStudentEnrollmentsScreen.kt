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
fun AdminStudentEnrollmentsScreen(onBack: () -> Unit) {
    val storage = TaskLinkApp.get().storage()
    val factory = remember(storage) {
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
        AdminStudentEnrollmentsViewModel.factory(repository)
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
            Text("Volver al inicio")
        }

        PageHeader(
            title = "Matrículas",
            subtitle = "Vincula a un estudiante activo con su sección."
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
                    optionLabel = { it.uid },
                    emptyMessage = "No hay estudiantes activos.",
                    enabled = state.canSelect,
                    onSelect = { model.selectStudent(it.uid) }
                )

                AssignmentPicker(
                    label = "Grado y sección",
                    options = state.sections,
                    selected = state.sections.firstOrNull { it.id == state.sectionId },
                    optionLabel = { "${it.grade} · ${it.name} (${it.schoolYear})" },
                    emptyMessage = "No hay secciones registradas.",
                    enabled = state.canSelect,
                    onSelect = { model.selectSection(it.id) }
                )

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
                    Text("Matrícula registrada.", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}