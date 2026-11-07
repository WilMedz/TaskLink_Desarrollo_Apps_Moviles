package com.example.tasklink.data.repository

interface EmailAuthRepository {

    suspend fun signIn(
        email: String,
        password: String
    ): FirebaseAccount

    fun currentAccount(): FirebaseAccount?

    suspend fun sendVerificationEmail()

    suspend fun refreshAccount(): FirebaseAccount?

    fun signOut()
}