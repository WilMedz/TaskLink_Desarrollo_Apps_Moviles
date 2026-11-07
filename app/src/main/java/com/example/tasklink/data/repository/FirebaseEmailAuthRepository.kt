package com.example.tasklink.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

data class FirebaseAccount(
    val uid: String,
    val email: String?,
    val emailVerified: Boolean
)

class FirebaseEmailAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : EmailAuthRepository {

    override suspend fun signIn(
        email: String,
        password: String
    ): FirebaseAccount {
        val cleanEmail = email.trim()

        require(cleanEmail.isNotBlank()) {
            "Ingresa tu correo electrónico."
        }

        require(password.isNotBlank()) {
            "Ingresa tu contraseña."
        }

        val result = auth.signInWithEmailAndPassword(
            cleanEmail,
            password
        ).await()

        val user = result.user
            ?: throw IllegalStateException(
                "No se pudo obtener la cuenta autenticada."
            )

        return user.toAccount()
    }

    override fun currentAccount(): FirebaseAccount? {
        return auth.currentUser?.toAccount()
    }

    override suspend fun sendVerificationEmail() {
        val user = auth.currentUser
            ?: throw IllegalStateException(
                "Primero debes iniciar sesión."
            )

        user.sendEmailVerification().await()
    }

    override suspend fun refreshAccount(): FirebaseAccount? {
        val user = auth.currentUser ?: return null

        user.reload().await()

        return auth.currentUser?.toAccount()
    }

    override fun signOut() {
        auth.signOut()
    }

    private fun FirebaseUser.toAccount(): FirebaseAccount {
        return FirebaseAccount(
            uid = uid,
            email = email,
            emailVerified = isEmailVerified
        )
    }
}