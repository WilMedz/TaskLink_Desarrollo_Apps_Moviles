package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.repository.StudentSection
import com.example.tasklink.data.repository.StudentSectionsRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class StudentSectionsUiState(
    val sections: List<StudentSection> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class StudentSectionsViewModel(
    private val repository: StudentSectionsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentSectionsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (_uiState.value.isLoading) return

        _uiState.value = StudentSectionsUiState(isLoading = true)

        viewModelScope.launch {
            try {
                _uiState.value = StudentSectionsUiState(
                    sections = repository.list()
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = when (error) {
                    is HttpException -> when (error.code()) {
                        401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                        403 -> "La consulta requiere una cuenta de estudiante activa y verificada."
                        else -> "El servidor no pudo cargar tus secciones."
                    }
                    is IOException -> "No se pudo conectar al servidor. Revisa tu conexión."
                    else -> "No se pudo leer la lista de secciones."
                }

                _uiState.value = StudentSectionsUiState(error = message)
            }
        }
    }

    companion object {
        fun factory(
            repository: StudentSectionsRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { StudentSectionsViewModel(repository) }
        }
    }
}