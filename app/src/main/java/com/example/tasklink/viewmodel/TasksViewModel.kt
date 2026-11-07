package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.model.AcademicTask
import com.example.tasklink.data.model.Course
import com.example.tasklink.data.model.SchoolSection
import com.example.tasklink.data.repository.AcademicCatalogRepository
import com.example.tasklink.data.repository.TaskRepository
import com.example.tasklink.domain.TaskFilter
import com.example.tasklink.domain.filterTasks
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TasksUiState(
    val title: String = "",
    val dueDate: String = "",
    val titleError: String? = null,
    val dueDateError: String? = null,
    val tasks: List<AcademicTask> = emptyList(),
    val courses: List<Course> = emptyList(),
    val sections: List<SchoolSection> = emptyList(),
    val selectedCourseId: String? = null,
    val selectedSectionId: String? = null,
    val courseError: String? = null,
    val sectionError: String? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val message: String? = null,
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val referenceDate: LocalDate = LocalDate.now(),
    val editingTaskId: String? = null,
    val pendingDeletion: AcademicTask? = null
) {
    val visibleTasks: List<AcademicTask>
        get() = filterTasks(
            tasks = tasks,
            filter = selectedFilter,
            referenceDate = referenceDate
        )
}

class TasksViewModel(
    private val repository: TaskRepository,
    private val catalogRepository: AcademicCatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TasksUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeTasks(),
                catalogRepository.observeCourses(),
                catalogRepository.observeSections()
            ) { tasks, courses, sections ->
                Triple(tasks, courses, sections)
            }
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            message = "No se pudieron cargar las tareas y el catálogo."
                        )
                    }
                }
                .collect { (tasks, courses, sections) ->
                    _uiState.update { state ->
                        state.copy(
                            tasks = tasks,
                            courses = courses,
                            sections = sections,
                            isLoading = false,
                            referenceDate = LocalDate.now()
                        )
                    }
                }
        }
    }

    fun onTitleChanged(value: String) {
        _uiState.update {
            if (it.isSaving) it else {
                it.copy(title = value, titleError = null)
            }
        }
    }

    fun onDueDateChanged(value: String) {
        _uiState.update {
            if (it.isSaving) it else {
                it.copy(dueDate = value, dueDateError = null)
            }
        }
    }

    fun onCourseSelected(id: String) {
        _uiState.update { state ->
            if (
                state.isSaving ||
                state.courses.none { it.id == id }
            ) {
                state
            } else {
                state.copy(
                    selectedCourseId = id,
                    courseError = null
                )
            }
        }
    }

    fun onSectionSelected(id: String) {
        _uiState.update { state ->
            if (
                state.isSaving ||
                state.sections.none { it.id == id }
            ) {
                state
            } else {
                state.copy(
                    selectedSectionId = id,
                    sectionError = null
                )
            }
        }
    }

    fun dismissMessage() {
        _uiState.update {
            it.copy(message = null)
        }
    }

    fun selectFilter(filter: TaskFilter) {
        _uiState.update {
            it.copy(
                selectedFilter = filter,
                referenceDate = LocalDate.now()
            )
        }
    }

    fun addTask() {
        val current = _uiState.value

        if (current.isSaving || current.isLoading) return

        val cleanTitle = current.title.trim()

        val titleError = when {
            cleanTitle.isBlank() ->
                "Ingresa el título."

            cleanTitle.length > 120 ->
                "Ingresa máximo 120 caracteres."

            else -> null
        }

        val parsedDate = try {
            LocalDate.parse(
                current.dueDate.trim(),
                DateTimeFormatter.ISO_LOCAL_DATE
                    .withResolverStyle(ResolverStyle.STRICT)
            )
        } catch (_: DateTimeParseException) {
            null
        }

        val dueDateError = when {
            parsedDate == null ->
                "Ingresa una fecha válida: AAAA-MM-DD."

            parsedDate.isBefore(LocalDate.now()) ->
                "La fecha no puede ser anterior a hoy."

            else -> null
        }

        val courseError = if (
            current.courses.any {
                it.id == current.selectedCourseId
            }
        ) {
            null
        } else {
            "Selecciona un curso registrado."
        }

        val sectionError = if (
            current.sections.any {
                it.id == current.selectedSectionId
            }
        ) {
            null
        } else {
            "Selecciona una sección registrada."
        }

        if (
            titleError != null ||
            dueDateError != null ||
            courseError != null ||
            sectionError != null
        ) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    dueDateError = dueDateError,
                    courseError = courseError,
                    sectionError = sectionError,
                    message = null
                )
            }
            return
        }

        val editingTaskId = current.editingTaskId

        val task = AcademicTask(
            id = editingTaskId ?: UUID.randomUUID().toString(),
            title = cleanTitle,
            dueDate = requireNotNull(parsedDate),
            courseId = requireNotNull(current.selectedCourseId),
            sectionId = requireNotNull(current.selectedSectionId)
        )

        _uiState.update {
            it.copy(
                isSaving = true,
                titleError = null,
                dueDateError = null,
                courseError = null,
                sectionError = null,
                message = null
            )
        }

        viewModelScope.launch {
            try {
                if (editingTaskId == null) {
                    repository.addTask(task)
                } else {
                    repository.updateTask(task)
                }

                _uiState.update {
                    clearForm(it).copy(
                        isSaving = false,
                        message = if (editingTaskId == null) {
                            "Tarea guardada."
                        } else {
                            "Tarea actualizada."
                        }
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = "No se pudo guardar. Inténtalo nuevamente."
                    )
                }
            }
        }
    }

    fun startEditing(task: AcademicTask) {
        _uiState.update {
            if (it.isSaving) it else {
                it.copy(
                    editingTaskId = task.id,
                    title = task.title,
                    dueDate = task.dueDate.toString(),
                    selectedCourseId = task.courseId,
                    selectedSectionId = task.sectionId,
                    titleError = null,
                    dueDateError = null,
                    courseError = null,
                    sectionError = null,
                    message = null
                )
            }
        }
    }

    fun cancelEditing() {
        _uiState.update {
            if (it.isSaving) it else {
                clearForm(it).copy(message = null)
            }
        }
    }

    fun requestDeletion(task: AcademicTask) {
        _uiState.update {
            if (it.isSaving) it else {
                it.copy(
                    pendingDeletion = task,
                    message = null
                )
            }
        }
    }

    fun cancelDeletion() {
        _uiState.update {
            if (it.isSaving) it else {
                it.copy(pendingDeletion = null)
            }
        }
    }

    fun confirmDeletion() {
        val current = _uiState.value
        val task = current.pendingDeletion ?: return

        if (current.isSaving) return

        _uiState.update {
            it.copy(isSaving = true, message = null)
        }

        viewModelScope.launch {
            try {
                repository.deleteTask(task.id)

                _uiState.update { state ->
                    val updated = if (state.editingTaskId == task.id) {
                        clearForm(state)
                    } else {
                        state
                    }

                    updated.copy(
                        isSaving = false,
                        pendingDeletion = null,
                        message = "Tarea eliminada."
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = "No se ha podido eliminar. Inténtalo nuevamente."
                    )
                }
            }
        }
    }

    private fun clearForm(state: TasksUiState): TasksUiState {
        return state.copy(
            editingTaskId = null,
            title = "",
            dueDate = "",
            selectedCourseId = null,
            selectedSectionId = null,
            titleError = null,
            dueDateError = null,
            courseError = null,
            sectionError = null
        )
    }

    companion object {
        fun factory(
            repository: TaskRepository,
            catalogRepository: AcademicCatalogRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TasksViewModel(
                    repository = repository,
                    catalogRepository = catalogRepository
                )
            }
        }
    }
}