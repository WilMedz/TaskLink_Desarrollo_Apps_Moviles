package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.repository.FirebaseAccount
import com.example.tasklink.data.repository.EmailAuthRepository
import com.example.tasklink.data.repository.FirebaseEmailAuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FirebaseAuthUiState(
    val account: FirebaseAccount? = null,
    val isBusy: Boolean = false,
    val message: String? = null
)

class FirebaseAuthViewModel(
    private val repository: EmailAuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FirebaseAuthUiState(
            account = repository.currentAccount()
        )
    )

    val uiState = _uiState.asStateFlow()

    fun signIn(email: String, password: String) {
        performOperation {
            val account = repository.signIn(email, password)

            _uiState.update {
                it.copy(
                    account = account,
                    message = "Inicio de sesión correcto."
                )
            }
        }
    }

    fun sendVerificationEmail() {
        if (_uiState.value.account == null) return

        performOperation {
            repository.sendVerificationEmail()

            _uiState.update {
                it.copy(
                    message = "Se envió un correo de verificación. Revisa también la carpeta de spam."
                )
            }
        }
    }

    fun refreshAccount() {
        performOperation {
            val account = repository.refreshAccount()

            _uiState.update {
                it.copy(
                    account = account,
                    message = when {
                        account == null ->
                            "No hay una sesión activa."

                        account.emailVerified ->
                            "Correo verificado."

                        else ->
                            "El correo todavía no está verificado."
                    }
                )
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isBusy) return

        repository.signOut()

        _uiState.value = FirebaseAuthUiState(
            message = "Sesión de Firebase cerrada."
        )
    }

    private fun performOperation(
        operation: suspend () -> Unit
    ) {
        if (_uiState.value.isBusy) return

        _uiState.update {
            it.copy(
                isBusy = true,
                message = null
            )
        }

        viewModelScope.launch {
            try {
                operation()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                showMessage(
                    "No se pudo iniciar sesión. Revisa el correo y la contraseña."
                )
            } catch (_: FirebaseAuthInvalidUserException) {
                repository.signOut()

                _uiState.update {
                    it.copy(
                        account = null,
                        message = "La cuenta no está disponible. Revisa tus datos."
                    )
                }
            } catch (_: FirebaseNetworkException) {
                showMessage(
                    "No se pudo conectar con Firebase. Revisa tu conexión."
                )
            } catch (_: FirebaseTooManyRequestsException) {
                showMessage(
                    "Se realizaron demasiados intentos. Espera antes de volver a intentar."
                )
            } catch (exception: IllegalArgumentException) {
                showMessage(
                    exception.message ?: "Revisa los datos ingresados."
                )
            } catch (_: Exception) {
                showMessage(
                    "No se pudo completar la operación."
                )
            } finally {
                _uiState.update {
                    it.copy(isBusy = false)
                }
            }
        }
    }

    private fun showMessage(message: String) {
        _uiState.update {
            it.copy(message = message)
        }
    }

    companion object {
        fun factory(
            repository: EmailAuthRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                FirebaseAuthViewModel(repository)
            }
        }
    }
}