package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

data class TaskDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val dueDate: LocalDate
)

data class TasksUiState(
    val title: String = "",
    val dueDate: String = "",
    val titleError: String? = null,
    val dueDateError: String? = null,
    val tasks: List<TaskDraft> = emptyList()
)

class TasksViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TasksUiState())
    val uiState = _uiState.asStateFlow()

    fun onTitleChanged(value: String) {
        _uiState.update {
            it.copy(title = value, titleError = null)
        }
    }

    fun onDueDateChanged(value: String) {
        _uiState.update {
            it.copy(dueDate = value, dueDateError = null)
        }
    }

    fun addTask() {
        val current = _uiState.value
        val cleanTitle = current.title.trim()

        val titleError = when {
            cleanTitle.isBlank() -> "Ingresa el título."
            cleanTitle.length > 120 -> "Ingresa máximo 120 caracteres."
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
            parsedDate == null -> "Ingresa una fecha válida: AAAA-MM-DD."
            parsedDate.isBefore(LocalDate.now()) ->
                "La fecha no puede ser anterior a hoy."
            else -> null
        }

        if (titleError != null || dueDateError != null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    dueDateError = dueDateError
                )
            }
            return
        }

        val task = TaskDraft(
            title = cleanTitle,
            dueDate = requireNotNull(parsedDate)
        )

        _uiState.update {
            it.copy(
                title = "",
                dueDate = "",
                titleError = null,
                dueDateError = null,
                tasks = it.tasks + task
            )
        }
    }
}