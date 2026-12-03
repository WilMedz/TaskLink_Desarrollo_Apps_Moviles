package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklink.data.repository.TeacherAssignment
import com.example.tasklink.data.repository.TeacherAssignmentsRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class TeacherAssignmentsUiState(
    val assignments: List<TeacherAssignment> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class TeacherAssignmentsViewModel(
    private val repository: TeacherAssignmentsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeacherAssignmentsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (_uiState.value.isLoading) return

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