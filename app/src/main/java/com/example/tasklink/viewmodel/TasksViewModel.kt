package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.model.AcademicTask
import com.example.tasklink.data.repository.TaskRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.tasklink.domain.TaskFilter
import com.example.tasklink.domain.filterTasks



data class TasksUiState(
    val title: String = "",
    val dueDate: String = "",
    val titleError: String? = null,
    val dueDateError: String? = null,
    val tasks: List<AcademicTask> = emptyList(),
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
    private val repository: TaskRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TasksUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeTasks()
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            message = "Error al cargar las tareas."
                        )
                    }
                }
                .collect { tasks ->
                    _uiState.update { state ->
                        state.copy(
                            tasks = tasks,
                            isLoading = false,
                            referenceDate = LocalDate.now()
                        )
                    }
                }

        }
    }

    fun onTitleChanged(value: String) {
        _uiState.update {
            if (it.isSaving) {
                it
            } else {
                it.copy(title = value, titleError = null)
            }
        }
    }

    fun onDueDateChanged(value: String) {
        _uiState.update {
            if (it.isSaving) {
                it
            } else {
                it.copy(dueDate = value, dueDateError = null)
            }
        }
    }

    fun dismissMessage() {
        _uiState.update {
            it.copy(message = null)
        }
    }

    fun addTask() {
        val current = _uiState.value

        if (current.isSaving) return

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

        if (titleError != null || dueDateError != null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    dueDateError = dueDateError,
                    message = null
                )
            }
            return
        }

        val editingTaskId = current.editingTaskId

        val task = AcademicTask(
            id = editingTaskId ?: UUID.randomUUID().toString(),
            title = cleanTitle,
            dueDate = requireNotNull(parsedDate)
        )

        _uiState.update {
            it.copy(
                isSaving = true,
                titleError = null,
                dueDateError = null,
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
                    it.copy(
                        editingTaskId = null,
                        title = "",
                        dueDate = "",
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

    companion object {

        fun factory(
            repository: TaskRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TasksViewModel(repository)
            }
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


    fun startEditing(task: AcademicTask) {
        _uiState.update {
            if (it.isSaving) {
                it
            } else {
                it.copy(
                    editingTaskId = task.id,
                    title = task.title,
                    dueDate = task.dueDate.toString(),
                    titleError = null,
                    dueDateError = null,
                    message = null
                )
            }
        }
    }

    fun cancelEditing() {
        _uiState.update {
            if (it.isSaving) {
                it
            } else {
                it.copy(
                    editingTaskId = null,
                    title = "",
                    dueDate = "",
                    titleError = null,
                    dueDateError = null,
                    message = null
                )
            }
        }
    }

    fun requestDeletion(task: AcademicTask) {
        _uiState.update {
            if (it.isSaving) {
                it
            } else {
                it.copy(
                    pendingDeletion = task,
                    message = null
                )
            }
        }
    }

    fun cancelDeletion() {
        _uiState.update {
            if (it.isSaving) {
                it
            } else {
                it.copy(pendingDeletion = null)
            }
        }
    }

    fun confirmDeletion() {
        val current = _uiState.value
        val task = current.pendingDeletion ?: return

        if (current.isSaving) return

        _uiState.update {
            it.copy(
                isSaving = true,
                message = null
            )
        }

        viewModelScope.launch {
            try {
                repository.deleteTask(task.id)

                _uiState.update { state ->
                    val deletingEditedTask =
                        state.editingTaskId == task.id

                    state.copy(
                        isSaving = false,
                        pendingDeletion = null,
                        editingTaskId = if (deletingEditedTask) {
                            null
                        } else {
                            state.editingTaskId
                        },
                        title = if (deletingEditedTask) {
                            ""
                        } else {
                            state.title
                        },
                        dueDate = if (deletingEditedTask) {
                            ""
                        } else {
                            state.dueDate
                        },
                        titleError = if (deletingEditedTask) {
                            null
                        } else {
                            state.titleError
                        },
                        dueDateError = if (deletingEditedTask) {
                            null
                        } else {
                            state.dueDateError
                        },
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


}