@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.tasklink.viewmodel

import android.app.Application
import com.example.tasklink.data.repository.EmailAuthRepository
import com.example.tasklink.data.repository.FirebaseAccount
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeEmailAuthRepository : EmailAuthRepository {

    var account: FirebaseAccount? = null
    var refreshedAccount: FirebaseAccount? = null
    var signInFailure: Exception? = null
    var signInGate: CompletableDeferred<Unit>? = null

    var signInCalls = 0
    var verificationCalls = 0
    var signOutCalls = 0

    override suspend fun signIn(
        email: String,
        password: String
    ): FirebaseAccount {
        signInCalls++
        signInGate?.await()

        signInFailure?.let { throw it }

        val result = FirebaseAccount(
            uid = "test-user",
            email = email.trim(),
            emailVerified = false
        )

        account = result
        return result
    }

    override fun currentAccount(): FirebaseAccount? {
        return account
    }

    override suspend fun sendVerificationEmail() {
        verificationCalls++
    }

    override suspend fun refreshAccount(): FirebaseAccount? {
        account = refreshedAccount
        return account
    }

    override fun signOut() {
        signOutCalls++
        account = null
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(
    application = Application::class,
    manifest = Config.NONE,
    sdk = [28]
)
class FirebaseAuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun account(
        verified: Boolean = false
    ) = FirebaseAccount(
        uid = "test-user",
        email = "prueba@example.com",
        emailVerified = verified
    )

    @Test
    fun initialState_withoutSession_hasNoAccount() = runTest {
        val viewModel = FirebaseAuthViewModel(
            FakeEmailAuthRepository()
        )

        assertNull(viewModel.uiState.value.account)
        assertFalse(viewModel.uiState.value.isBusy)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun successfulSignIn_publishesAccount() = runTest {
        val repository = FakeEmailAuthRepository()
        val viewModel = FirebaseAuthViewModel(repository)

        viewModel.signIn(
            "prueba@example.com",
            "clave-de-prueba"
        )

        assertTrue(viewModel.uiState.value.isBusy)

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(account(), state.account)
        assertFalse(state.isBusy)
        assertEquals(
            "Inicio de sesión correcto.",
            state.message
        )
        assertEquals(1, repository.signInCalls)
    }

    @Test
    fun invalidCredentials_doNotCreateSession() = runTest {
        val repository = FakeEmailAuthRepository().apply {
            signInFailure = FirebaseAuthInvalidCredentialsException(
                "ERROR_INVALID_CREDENTIAL",
                "Credenciales rechazadas en la prueba"
            )
        }

        val viewModel = FirebaseAuthViewModel(repository)

        viewModel.signIn(
            "prueba@example.com",
            "clave-incorrecta"
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertNull(state.account)
        assertFalse(state.isBusy)
        assertEquals(
            "No se pudo iniciar sesión. Revisa el correo y la contraseña.",
            state.message
        )
    }

    @Test
    fun networkFailure_isDisplayed() = runTest {
        val repository = FakeEmailAuthRepository().apply {
            signInFailure = FirebaseNetworkException(
                "Fallo de conexión simulado"
            )
        }

        val viewModel = FirebaseAuthViewModel(repository)

        viewModel.signIn(
            "prueba@example.com",
            "clave-de-prueba"
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertNull(state.account)
        assertFalse(state.isBusy)
        assertEquals(
            "No se pudo conectar con Firebase. Revisa tu conexión.",
            state.message
        )
    }

    @Test
    fun verificationEmail_isRequestedForSignedInAccount() = runTest {
        val repository = FakeEmailAuthRepository().apply {
            account = account()
        }

        val viewModel = FirebaseAuthViewModel(repository)

        viewModel.sendVerificationEmail()

        advanceUntilIdle()

        assertEquals(1, repository.verificationCalls)
        assertFalse(viewModel.uiState.value.isBusy)
        assertEquals(
            "Se envió un correo de verificación. Revisa también la carpeta de spam.",
            viewModel.uiState.value.message
        )
    }

    @Test
    fun refreshingAccount_updatesVerificationStatus() = runTest {
        val repository = FakeEmailAuthRepository().apply {
            account = account(verified = false)
            refreshedAccount = account(verified = true)
        }

        val viewModel = FirebaseAuthViewModel(repository)

        assertEquals(
            false,
            viewModel.uiState.value.account?.emailVerified
        )

        viewModel.refreshAccount()

        advanceUntilIdle()

        assertEquals(
            true,
            viewModel.uiState.value.account?.emailVerified
        )
        assertEquals(
            "Correo verificado.",
            viewModel.uiState.value.message
        )
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun signOut_clearsAccount() = runTest {
        val repository = FakeEmailAuthRepository().apply {
            account = account()
        }

        val viewModel = FirebaseAuthViewModel(repository)

        viewModel.signOut()

        assertNull(repository.account)
        assertNull(viewModel.uiState.value.account)
        assertEquals(1, repository.signOutCalls)
        assertEquals(
            "Sesión de Firebase cerrada.",
            viewModel.uiState.value.message
        )
    }

    @Test
    fun repeatedSignIn_whileBusy_isIgnored() = runTest {
        val gate = CompletableDeferred<Unit>()

        val repository = FakeEmailAuthRepository().apply {
            signInGate = gate
        }

        val viewModel = FirebaseAuthViewModel(repository)

        viewModel.signIn(
            "prueba@example.com",
            "clave-de-prueba"
        )

        runCurrent()

        viewModel.signIn(
            "prueba@example.com",
            "clave-de-prueba"
        )

        runCurrent()

        assertEquals(1, repository.signInCalls)
        assertTrue(viewModel.uiState.value.isBusy)

        gate.complete(Unit)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBusy)
        assertEquals(account(), viewModel.uiState.value.account)
    }
}