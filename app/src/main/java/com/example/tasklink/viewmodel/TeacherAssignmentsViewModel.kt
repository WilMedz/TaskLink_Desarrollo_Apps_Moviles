package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklink.data.repository.PublishTeacherTaskRequest
import com.example.tasklink.data.repository.PublishedTeacherTask
import com.example.tasklink.data.repository.TeacherAssignment
import com.example.tasklink.data.repository.TeacherAssignmentsRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.flow.update

data class TeacherCourseUiState(
    val assignmentId: Long,
    val tasks: List<PublishedTeacherTask> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

data class TeacherAssignmentsUiState(
    val assignments: List<TeacherAssignment> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isPublishing: Boolean = false,
    val publishError: String? = null,
    val publishedTaskId: Long? = null,
    val course: TeacherCourseUiState? = null
)

class TeacherAssignmentsViewModel(
    private val repository: TeacherAssignmentsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeacherAssignmentsUiState())
    val uiState = _uiState.asStateFlow()
    private var courseLoad: Job? = null

    init {
        load()
    }

    fun clearPublicationFeedback() {
        _uiState.update { it.copy(publishError = null, publishedTaskId = null) }
    }

    fun loadPublishedTasks(assignmentId: Long) {
        val current = _uiState.value
        if (current.isPublishing || current.assignments.none { it.assignmentId == assignmentId }) return
        val course = current.course
        if (course != null && course.assignmentId == assignmentId && course.isLoading) return

        courseLoad?.cancel()
        _uiState.update {
            it.copy(
                course = TeacherCourseUiState(assignmentId),
                publishError = null,
                publishedTaskId = null
            )
        }
        courseLoad = viewModelScope.launch {
            try {
                val tasks = repository.listPublishedTasks(assignmentId)
                _uiState.update {
                    it.copy(course = TeacherCourseUiState(assignmentId, tasks, isLoading = false))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = when ((error as? HttpException)?.code()) {
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403, 404 -> "Este curso ya no está disponible para tu cuenta."
                    else -> "No se pudieron cargar las tareas publicadas. Revisa tu conexión."
                }
                _uiState.update {
                    it.copy(course = TeacherCourseUiState(assignmentId, isLoading = false, error = message))
                }
            }
        }
    }

    fun publishTask(assignmentId: Long, title: String, description: String, dueDate: String) {
        val state = _uiState.value
        if (state.isPublishing || state.publishedTaskId != null) return
        if (state.assignments.none { it.assignmentId == assignmentId }) return
        val course = state.course ?: return
        if (course.assignmentId != assignmentId || course.isLoading) return

        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > 120) {
            _uiState.update { it.copy(publishError = "Escribe un título de 1 a 120 caracteres.") }
            return
        }

        val date = try {
            LocalDate.parse(dueDate.trim())
        } catch (_: DateTimeParseException) {
            _uiState.update { it.copy(publishError = "Ingresa la fecha en formato AAAA-MM-DD.") }
            return
        }

        if (date.isBefore(LocalDate.now())) {
            _uiState.update { it.copy(publishError = "La fecha límite debe ser hoy o posterior.") }
            return
        }

        _uiState.update { it.copy(isPublishing = true, publishError = null) }

        viewModelScope.launch {
            try {
                val task = repository.publish(
                    PublishTeacherTaskRequest(
                        assignmentId = assignmentId,
                        title = cleanTitle,
                        description = description.trim(),
                        dueDate = date.toString()
                    )
                )
                _uiState.update { current ->
                    val updatedCourse = current.course?.let { currentCourse ->
                        val tasks = (currentCourse.tasks.filterNot { it.id == task.id } + task)
                            .sortedWith(
                                compareByDescending<PublishedTeacherTask> { it.dueDate }
                                    .thenByDescending { it.id }
                            )
                        currentCourse.copy(tasks = tasks)
                    }
                    current.copy(
                        course = updatedCourse,
                        isPublishing = false,
                        publishedTaskId = task.id
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = when ((error as? HttpException)?.code()) {
                    400 -> "Revisa el título y la fecha límite."
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para publicar tareas."
                    404 -> "Esta asignación ya no está disponible."
                    else -> "No se pudo confirmar la publicación."
                }
                _uiState.update { it.copy(isPublishing = false, publishError = message) }
            }
        }
    }

    fun load() {
        if (_uiState.value.isLoading || _uiState.value.isPublishing) return

        courseLoad?.cancel()
        _uiState.value = TeacherAssignmentsUiState(isLoading = true)

        viewModelScope.launch {
            try {
                _uiState.value = TeacherAssignmentsUiState(
                    assignments = repository.list()
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = when (error) {
                    is HttpException -> when (error.code()) {
                        401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                        403 -> "Tu cuenta no tiene acceso a las asignaciones docentes."
                        else -> "El servidor no pudo cargar tus cursos."
                    }
                    is IOException ->
                        "No se pudo conectar al servidor. Revisa tu conexión."
                    else -> "No se pudo leer la lista de cursos."
                }

                _uiState.value = TeacherAssignmentsUiState(error = message)
            }
        }
    }
}
