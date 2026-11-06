package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.repository.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val notificationsEnabled: Boolean = true,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val message: String? = null
)

class ProfileViewModel(
    private val repository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.notificationsEnabled
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            message = "No se pudo leer la preferencia."
                        )
                    }
                }
                .collect { enabled ->
                    _uiState.update { state ->
                        state.copy(
                            notificationsEnabled = enabled,
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        val current = _uiState.value

        if (current.isLoading || current.isSaving) return

        _uiState.update {
            it.copy(
                isSaving = true,
                message = null
            )
        }

        viewModelScope.launch {
            try {
                repository.setNotificationsEnabled(enabled)

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = "Preferencia guardada."
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = "No se pudo guardar la preferencia."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: PreferencesRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ProfileViewModel(repository)
            }
        }
    }
}