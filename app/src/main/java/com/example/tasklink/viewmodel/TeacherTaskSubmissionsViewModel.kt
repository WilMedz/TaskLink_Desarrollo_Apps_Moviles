package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklink.data.repository.TeacherGrade
import com.example.tasklink.data.repository.TeacherTaskSubmission
import com.example.tasklink.data.repository.TeacherTaskSubmissionsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class TeacherTaskSubmissionsUiState(
    val submissions: List<TeacherTaskSubmission> = emptyList(),
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val isSaving: Boolean = false,
    val gradeError: String? = null,
    val savedSubmissionId: Long? = null
)

class TeacherTaskSubmissionsViewModel(
    private val taskId: Long,
    private val repository: TeacherTaskSubmissionsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeacherTaskSubmissionsUiState())
    val uiState = _uiState.asStateFlow()
    private var loadJob: Job? = null

    fun load() {
        if (loadJob?.isActive == true || _uiState.value.isSaving) return

        _uiState.update { it.copy(isLoading = true, loadError = null, savedSubmissionId = null) }
        loadJob = viewModelScope.launch {
            try {
                val submissions = repository.list(taskId)
                _uiState.update { it.copy(submissions = submissions, isLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, loadError = message(error, "No se pudieron cargar las entregas."))
                }
            }
        }
    }

    fun clearGradeFeedback() {
        _uiState.update { it.copy(gradeError = null, savedSubmissionId = null) }
    }

    fun grade(submissionId: Long, grade: Int, feedback: String) {
        val state = _uiState.value
        if (state.isLoading || state.isSaving || state.submissions.none { it.id == submissionId }) return
        _uiState.update { it.copy(isSaving = true, gradeError = null, savedSubmissionId = null) }
        viewModelScope.launch {
            try {
                val result = repository.grade(taskId, submissionId, TeacherGrade(grade, feedback))
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        savedSubmissionId = submissionId,
                        submissions = current.submissions.map { submission ->
                            if (submission.id == submissionId) {
                                submission.copy(grade = result.grade, feedback = result.feedback)
                            } else {
                                submission
                            }
                        }
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, gradeError = message(error, "No se pudo guardar la calificación."))
                }
            }
        }
    }

    private fun message(error: Exception, fallback: String): String =
        when ((error as? HttpException)?.code()) {
            400 -> "Revisa que la nota sea de 0 a 20 y el comentario tenga hasta 1000 caracteres."
            401 -> "Tu sesión venció. Vuelve a iniciar sesión."
            403 -> "Tu cuenta no tiene permiso para revisar esta tarea."
            404 -> "La tarea o la entrega ya no están disponibles."
            else -> fallback
        }
}
