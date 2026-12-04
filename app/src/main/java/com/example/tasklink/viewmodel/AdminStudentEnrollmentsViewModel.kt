package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.repository.AdminAccount
import com.example.tasklink.data.repository.AdminAccountsException
import com.example.tasklink.data.repository.AdminSectionOption
import com.example.tasklink.data.repository.AdminStudentEnrollmentException
import com.example.tasklink.data.repository.AdminStudentEnrollmentsRepository
import com.example.tasklink.data.repository.AdminTeachingAssignmentException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminStudentEnrollmentsUiState(
    val students: List<AdminAccount> = emptyList(),
    val sections: List<AdminSectionOption> = emptyList(),
    val studentUid: String? = null,
    val sectionId: Long? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val saveError: String? = null,
    val savedEnrollmentId: Long? = null
) {
    val canSelect: Boolean
        get() = !isLoading && !isSaving && loadError == null

    val canSave: Boolean
        get() = canSelect && studentUid != null && sectionId != null
}

class AdminStudentEnrollmentsViewModel(
    private val repository: AdminStudentEnrollmentsRepository,
    initialSectionId: Long? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminStudentEnrollmentsUiState(sectionId = initialSectionId))
    val uiState = _uiState.asStateFlow()

    init {
        loadOptions()
    }

    fun loadOptions() {
        val current = _uiState.value
        if (current.isLoading || current.isSaving) return

        _uiState.update {
            it.copy(isLoading = true, loadError = null)
        }

        viewModelScope.launch {
            try {
                val students = repository.loadActiveStudents()
                val sections = repository.loadSections()

                _uiState.update { state ->
                    state.copy(
                        students = students,
                        sections = sections,
                        studentUid = state.studentUid?.takeIf { uid ->
                            students.any { it.uid == uid }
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
                            "No se pudieron cargar los estudiantes y las secciones."
                        )
                    )
                }
            }
        }
    }

    fun selectStudent(uid: String) {
        val current = _uiState.value
        if (current.canSelect && current.students.any { it.uid == uid }) {
            _uiState.value = current.copy(
                studentUid = uid,
                saveError = null,
                savedEnrollmentId = null
            )
        }
    }

    fun selectSection(id: Long) {
        val current = _uiState.value
        if (current.canSelect && current.sections.any { it.id == id }) {
            _uiState.value = current.copy(
                sectionId = id,
                saveError = null,
                savedEnrollmentId = null
            )
        }
    }

    fun saveEnrollment() {
        val current = _uiState.value
        if (!current.canSelect) return

        val studentUid = current.studentUid ?: return
        val sectionId = current.sectionId ?: return

        _uiState.update {
            it.copy(isSaving = true, saveError = null, savedEnrollmentId = null)
        }

        viewModelScope.launch {
            try {
                val enrollmentId = repository.createEnrollment(studentUid, sectionId)

                _uiState.update {
                    it.copy(
                        studentUid = null,
                        isSaving = false,
                        savedEnrollmentId = enrollmentId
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
                            "No se pudo confirmar el guardado de la matrícula."
                        )
                    )
                }
            }
        }
    }

    private fun errorMessage(exception: Exception, fallback: String): String {
        return when (exception) {
            is AdminAccountsException,
            is AdminTeachingAssignmentException,
            is AdminStudentEnrollmentException -> exception.message ?: fallback
            else -> fallback
        }
    }

    companion object {
        fun factory(
            repository: AdminStudentEnrollmentsRepository,
            initialSectionId: Long?
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { AdminStudentEnrollmentsViewModel(repository, initialSectionId) }
        }
    }
}
