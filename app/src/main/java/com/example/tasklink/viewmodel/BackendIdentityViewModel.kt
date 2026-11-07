package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.repository.BackendIdentity
import com.example.tasklink.data.repository.BackendIdentityException
import com.example.tasklink.data.repository.BackendIdentityRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BackendIdentityUiState(
    val identity: BackendIdentity? = null,
    val isLoading: Boolean = false,
    val message: String? = null
)

class BackendIdentityViewModel(
    private val repository: BackendIdentityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackendIdentityUiState())
    val uiState = _uiState.asStateFlow()

    fun verifyIdentity() {
        if (_uiState.value.isLoading) return

        _uiState.value = BackendIdentityUiState(
            isLoading = true
        )

        viewModelScope.launch {
            try {
                val identity = repository.verifyIdentity()

                _uiState.value = BackendIdentityUiState(
                    identity = identity,
                    message = "El backend confirmó tu identidad Firebase."
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: BackendIdentityException) {
                _uiState.value = BackendIdentityUiState(
                    message = exception.message
                )
            } catch (_: IOException) {
                _uiState.value = BackendIdentityUiState(
                    message = "No se pudo conectar con el backend. Revisa el servidor y la conexión USB."
                )
            } catch (_: Exception) {
                _uiState.value = BackendIdentityUiState(
                    message = "No se pudo completar la comprobación. Revisa también la conexión a Firebase."
                )
            }
        }
    }

    companion object {
        fun factory(
            repository: BackendIdentityRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BackendIdentityViewModel(repository)
            }
        }
    }
}