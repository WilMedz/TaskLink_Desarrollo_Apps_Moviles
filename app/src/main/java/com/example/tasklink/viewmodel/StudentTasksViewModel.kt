package com.example.tasklink.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklink.data.repository.StudentTask
import com.example.tasklink.data.repository.StudentTaskAttachmentException
import com.example.tasklink.data.repository.StudentTasksRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import com.example.tasklink.data.repository.StudentSubmissionDetail
import kotlinx.coroutines.Job

data class StudentTasksUiState(
    val tasks: List<StudentTask> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null
)

data class SubmissionDetailUiState(
    val taskId: Long,
    val isLoading: Boolean = true,
    val detail: StudentSubmissionDetail? = null,
    val error: String? = null
)

class StudentTasksViewModel(
    private val repository: StudentTasksRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentTasksUiState())
    val uiState = _uiState.asStateFlow()

    private val _submissionDetail = MutableStateFlow<SubmissionDetailUiState?>(null)
    val submissionDetail = _submissionDetail.asStateFlow()

    private var detailJob: Job? = null

    fun openSubmissionDetail(taskId: Long) {
        detailJob?.cancel()
        _submissionDetail.value = SubmissionDetailUiState(taskId)

        detailJob = viewModelScope.launch {
            try {
                val detail = repository.getSubmissionDetail(taskId)
                _submissionDetail.value = SubmissionDetailUiState(
                    taskId = taskId,
                    isLoading = false,
                    detail = detail
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = when ((error as? HttpException)?.code()) {
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para consultar esta entrega."
                    404 -> "No se encontró la entrega."
                    else -> "No se pudo cargar el detalle. Puedes reintentar."
                }
                _submissionDetail.value = SubmissionDetailUiState(
                    taskId = taskId,
                    isLoading = false,
                    error = message
                )
            }
        }
    }

    fun closeSubmissionDetail() {
        detailJob?.cancel()
        _submissionDetail.value = null
    }

    init {
        load()
    }

    fun load() {
        val current = _uiState.value
        if (current.isLoading || current.isSubmitting) return

        _uiState.value = StudentTasksUiState(isLoading = true)

        viewModelScope.launch {
            try {
                _uiState.value = StudentTasksUiState(tasks = repository.list())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = when (error) {
                    is HttpException -> when (error.code()) {
                        401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                        403 -> "La consulta requiere una cuenta de estudiante activa y verificada."
                        else -> "El servidor no pudo cargar tus tareas."
                    }

                    is IOException -> "No se pudo conectar al servidor."
                    else -> "No se pudieron leer las tareas."
                }

                _uiState.value = StudentTasksUiState(error = message)
            }
        }
    }

    fun clearSubmitError() {
        _uiState.update { it.copy(submitError = null) }
    }

    fun submitTask(taskId: Long, comment: String, attachmentUri: Uri? = null) {
        val current = _uiState.value
        if (current.isLoading || current.isSubmitting) return
        if (current.tasks.none { it.id == taskId && it.submissionStatus == null }) return

        _uiState.update { it.copy(isSubmitting = true, submitError = null) }

        viewModelScope.launch {
            try {
                val receipt = repository.submit(taskId, comment, attachmentUri)

                _uiState.update { state ->
                    state.copy(
                        isSubmitting = false,
                        tasks = state.tasks.map { task ->
                            if (task.id == taskId) {
                                task.copy(submissionStatus = receipt.status)
                            } else {
                                task
                            }
                        }
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = when (error) {
                    is StudentTaskAttachmentException ->
                        error.message ?: "No se pudo leer el archivo."

                    is HttpException -> when (error.code()) {
                        401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                        403 -> "Tu cuenta no tiene permiso para entregar tareas."
                        404 -> "Esta tarea ya no está disponible."
                        413 -> "El archivo supera los 10 MB."
                        else -> "No se pudo confirmar la entrega. Puedes reintentar."
                    }

                    else -> "No se pudo confirmar la entrega. Puedes reintentar."
                }

                _uiState.update { it.copy(isSubmitting = false, submitError = message) }
            }
        }
    }
}