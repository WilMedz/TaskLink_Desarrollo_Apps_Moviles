package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.repository.AdminAccount
import com.example.tasklink.data.repository.AdminAccountsException
import com.example.tasklink.data.repository.AdminCourseOption
import com.example.tasklink.data.repository.AdminSectionOption
import com.example.tasklink.data.repository.AdminTeachingAssignmentException
import com.example.tasklink.data.repository.AdminTeachingAssignmentsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminTeachingAssignmentsUiState(
    val teachers: List<AdminAccount> = emptyList(),
    val courses: List<AdminCourseOption> = emptyList(),
    val sections: List<AdminSectionOption> = emptyList(),
    val teacherUid: String? = null,
    val courseId: Long? = null,
    val sectionId: Long? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val saveError: String? = null,
    val savedAssignmentId: Long? = null,
    val savedSectionId: Long? = null,
    val isCreatingCatalogItem: Boolean = false,
    val catalogError: String? = null,
    val catalogMessage: String? = null
) {
    val canSelect: Boolean
        get() = !isLoading && !isSaving && !isCreatingCatalogItem && loadError == null


    val canSave: Boolean
        get() = canSelect && teacherUid != null && courseId != null && sectionId != null
}

class AdminTeachingAssignmentsViewModel(
    private val repository: AdminTeachingAssignmentsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminTeachingAssignmentsUiState())
    val uiState = _uiState.asStateFlow()



    init {
        loadOptions()
    }


    fun loadOptions() {
        val current = _uiState.value
        if (current.isLoading || current.isSaving || current.isCreatingCatalogItem) return
        _uiState.update {
            it.copy(
                isLoading = true,
                loadError = null,
                saveError = null,
                savedAssignmentId = null
            )
        }

        viewModelScope.launch {
            try {
                val teachers = repository.loadActiveTeachers()
                val courses = repository.loadCourses()
                val sections = repository.loadSections()

                _uiState.update { state ->
                    state.copy(
                        teachers = teachers,
                        courses = courses,
                        sections = sections,
                        teacherUid = state.teacherUid?.takeIf { uid ->
                            teachers.any { it.uid == uid }
                        },
                        courseId = state.courseId?.takeIf { id ->
                            courses.any { it.id == id }
                        },
                        sectionId = state.sectionId?.takeIf { id ->
                            sections.any { it.id == id }
                        },
                        isLoading = false
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = errorMessage(
                            exception,
                            "No se pudieron cargar las opciones de asignación."
                        )
                    )
                }
            }
        }
    }

    fun selectTeacher(uid: String) {
        val current = _uiState.value
        if (current.canSelect && current.teachers.any { it.uid == uid }) {
            _uiState.value = current.copy(
                teacherUid = uid,
                saveError = null,
                savedAssignmentId = null
            )
        }
    }

    fun selectCourse(id: Long) {
        val current = _uiState.value
        if (current.canSelect && current.courses.any { it.id == id }) {
            _uiState.value = current.copy(
                courseId = id,
                saveError = null,
                savedAssignmentId = null
            )
        }
    }

    fun selectSection(id: Long) {
        val current = _uiState.value
        if (current.canSelect && current.sections.any { it.id == id }) {
            _uiState.value = current.copy(
                sectionId = id,
                saveError = null,
                savedAssignmentId = null
            )
        }
    }

    fun saveAssignment() {
        val current = _uiState.value
        if (!current.canSelect) return

        val teacherUid = current.teacherUid ?: return
        val courseId = current.courseId ?: return
        val sectionId = current.sectionId ?: return

        _uiState.update {
            it.copy(isSaving = true, saveError = null, savedAssignmentId = null)
        }

        viewModelScope.launch {
            try {
                val assignmentId = repository.createAssignment(
                    teacherUid = teacherUid,
                    courseId = courseId,
                    sectionId = sectionId
                )

                _uiState.update {
                    it.copy(
                        teacherUid = null,
                        courseId = null,
                        sectionId = null,
                        isSaving = false,
                        savedAssignmentId = assignmentId,
                        savedSectionId = sectionId
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveError = errorMessage(
                            exception,
                            "No se pudo confirmar el guardado de la asignación."
                        )
                    )
                }
            }
        }
    }

    fun clearCatalogFeedback() {
        _uiState.update { it.copy(catalogError = null, catalogMessage = null) }
    }

    fun createCourse(name: String) {
        if (name.isBlank()) return

        createCatalogItem(
            successMessage = "Curso registrado y seleccionado.",
            create = { repository.createCourse(name.trim()) },
            select = { state, id -> state.copy(courseId = id) }
        )
    }

    fun createSection(schoolYear: Int, grade: String, name: String) {
        if (schoolYear <= 0 || grade.isBlank() || name.isBlank()) return

        createCatalogItem(
            successMessage = "Sección registrada y seleccionada.",
            create = { repository.createSection(schoolYear, grade.trim(), name.trim()) },
            select = { state, id -> state.copy(sectionId = id) }
        )
    }

    private fun createCatalogItem(
        successMessage: String,
        create: suspend () -> Long,
        select: (AdminTeachingAssignmentsUiState, Long) -> AdminTeachingAssignmentsUiState
    ) {
        if (!_uiState.value.canSelect) return

        _uiState.update {
            it.copy(
                isCreatingCatalogItem = true,
                catalogError = null,
                catalogMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val id = create()
                _uiState.update {
                    select(it, id).copy(
                        isCreatingCatalogItem = false,
                        catalogMessage = successMessage
                    )
                }
                loadOptions()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isCreatingCatalogItem = false,
                        catalogError = errorMessage(
                            exception,
                            "No se pudo confirmar el registro. Revisa el catálogo antes de reintentar."
                        )
                    )
                }
            }
        }
    }

    private fun errorMessage(exception: Exception, fallback: String): String {
        return when (exception) {
            is AdminAccountsException,
            is AdminTeachingAssignmentException -> exception.message ?: fallback
            else -> fallback
        }
    }

    companion object {
        fun factory(
            repository: AdminTeachingAssignmentsRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { AdminTeachingAssignmentsViewModel(repository) }
        }
    }
}
