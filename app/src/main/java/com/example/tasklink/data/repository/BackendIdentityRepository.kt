package com.example.tasklink.data.repository

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

data class BackendIdentity(
    val uid: String,
    val emailVerified: Boolean
)

data class BackendIdentityResponse(
    val uid: String? = null,
    val emailVerified: Boolean? = null
)

interface BackendIdentityApi {

    @GET("me")
    suspend fun me(
        @Header("Authorization") authorization: String
    ): Response<BackendIdentityResponse>
}

class FirebaseIdentityToken(
    val uid: String,
    val token: String
)

interface FirebaseTokenProvider {

    suspend fun currentIdentityToken(): FirebaseIdentityToken
}

class FirebaseSdkTokenProvider(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : FirebaseTokenProvider {

    override suspend fun currentIdentityToken(): FirebaseIdentityToken {
        val user = auth.currentUser
            ?: throw BackendIdentityException(
                "Primero inicia sesión en TaskLink - Prueba Firebase."
            )

        val token = user.getIdToken(true).await().token

        if (token.isNullOrBlank()) {
            throw BackendIdentityException(
                "No se pudo obtener el token de Firebase."
            )
        }

        if (auth.currentUser?.uid != user.uid) {
            throw BackendIdentityException(
                "La sesión cambió. Vuelve a realizar la comprobación."
            )
        }

        return FirebaseIdentityToken(
            uid = user.uid,
            token = token
        )
    }
}

class BackendIdentityException(
    message: String
) : Exception(message)

class BackendIdentityRepository(
    private val api: BackendIdentityApi,
    private val tokenProvider: FirebaseTokenProvider
) {

    suspend fun verifyIdentity(): BackendIdentity {
        val firebaseIdentity = tokenProvider.currentIdentityToken()

        val response = api.me(
            authorization = "Bearer ${firebaseIdentity.token}"
        )

        if (!response.isSuccessful) {
            val message = when (response.code()) {
                401 ->
                    "El backend rechazó el token. Revisa su configuración Firebase."

                403 ->
                    "El backend no permite esta operación."

                else ->
                    "El backend no pudo completar la comprobación."
            }

            throw BackendIdentityException(message)
        }

        val body = response.body()
            ?: throw BackendIdentityException(
                "El backend devolvió una respuesta vacía."
            )

        val uid = body.uid
        val verified = body.emailVerified

        if (uid.isNullOrBlank() || verified == null) {
            throw BackendIdentityException(
                "La respuesta del backend está incompleta."
            )
        }

        if (uid != firebaseIdentity.uid) {
            throw BackendIdentityException(
                "La identidad del backend no coincide con la cuenta Firebase."
            )
        }

        return BackendIdentity(
            uid = uid,
            emailVerified = verified
        )
    }
}