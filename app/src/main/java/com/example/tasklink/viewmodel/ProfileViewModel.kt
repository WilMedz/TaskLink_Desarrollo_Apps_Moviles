package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.repository.PreferencesRepository
import com.example.tasklink.data.repository.ProfileAccount
import com.example.tasklink.data.repository.ProfileAccountException
import com.example.tasklink.data.repository.ProfileAccountRepository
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
    val message: String? = null,
    val account: ProfileAccount? = null,
    val isAccountLoading: Boolean = false,
    val accountMessage: String? = null
)

class ProfileViewModel(
    private val repository: PreferencesRepository,
    private val accountRepository: ProfileAccountRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.notificationsEnabled
                .catch { exception ->
                    if (exception is CancellationException) {
                        throw exception
                    }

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

        if (accountRepository != null) {
            refreshAccount()
        }
    }

    fun refreshAccount() {
        val source = accountRepository ?: return

        if (_uiState.value.isAccountLoading) {
            return
        }

        _uiState.update {
            it.copy(
                account = null,
                isAccountLoading = true,
                accountMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val account = source.loadAccount()

                _uiState.update {
                    it.copy(
                        account = account,
                        isAccountLoading = false,
                        accountMessage = null
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: ProfileAccountException) {
                _uiState.update {
                    it.copy(
                        isAccountLoading = false,
                        accountMessage = exception.message
                            ?: "No se pudo comprobar la cuenta."
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isAccountLoading = false,
                        accountMessage = "No se pudo consultar la cuenta. " +
                                "Comprueba tu conexión y vuelve a intentarlo."
                    )
                }
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        val current = _uiState.value

        if (current.isLoading || current.isSaving) {
            return
        }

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
            repository: PreferencesRepository,
            accountRepository: ProfileAccountRepository? = null
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    repository = repository,
                    accountRepository = accountRepository
                )
            }
        }
    }
}