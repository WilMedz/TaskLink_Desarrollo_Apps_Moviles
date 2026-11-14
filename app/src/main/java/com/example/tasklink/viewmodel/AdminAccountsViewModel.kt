package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.repository.AdminAccount
import com.example.tasklink.data.repository.AdminAccountsException
import com.example.tasklink.data.repository.AdminAccountsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminAccountsUiState(
    val accounts: List<AdminAccount> = emptyList(),
    val page: Int = 0,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
)

class AdminAccountsViewModel(
    private val repository: AdminAccountsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminAccountsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadPage(0)
    }

    fun refresh() {
        loadPage(_uiState.value.page)
    }

    fun previousPage() {
        val current = _uiState.value

        if (current.page > 0) {
            loadPage(current.page - 1)
        }
    }

    fun nextPage() {
        val current = _uiState.value

        if (current.page + 1 < current.totalPages) {
            loadPage(current.page + 1)
        }
    }

    private fun loadPage(page: Int) {
        if (_uiState.value.isLoading) {
            return
        }

        _uiState.update {
            it.copy(
                accounts = emptyList(),
                isLoading = true,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                val result = repository.loadPage(page)

                _uiState.update {
                    it.copy(
                        accounts = result.accounts,
                        page = result.page,
                        totalElements = result.totalElements,
                        totalPages = result.totalPages,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: AdminAccountsException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = exception.message
                            ?: "No se pudieron consultar los usuarios."
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "No se pudo conectar con el servidor. " +
                                "Comprueba la conexión e inténtalo nuevamente."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: AdminAccountsRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AdminAccountsViewModel(repository)
            }
        }
    }
}