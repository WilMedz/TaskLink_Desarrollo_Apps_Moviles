package com.example.tasklink.data.repository

import com.example.tasklink.data.local.SecureStorage
import com.example.tasklink.data.model.AccessResponse
import com.example.tasklink.util.AppRole
import com.google.firebase.auth.FirebaseAuth
import retrofit2.Response
import retrofit2.http.GET

data class ProfileAccount(
    val email: String,
    val role: AppRole,
    val roleChanged: Boolean
)

interface ProfileAccountApi {

    @GET("access")
    suspend fun access(): Response<AccessResponse>
}

interface ProfileAccountRepository {

    suspend fun loadAccount(): ProfileAccount
}

class ProfileAccountException(
    message: String
) : Exception(message)

class BackendProfileAccountRepository(
    private val api: ProfileAccountApi,
    private val storage: SecureStorage,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ProfileAccountRepository {

    override suspend fun loadAccount(): ProfileAccount {
        val user = auth.currentUser
            ?: throw ProfileAccountException(
                "La sesión no está disponible. Vuelve a iniciar sesión."
            )

        val uid = user.uid
        val sessionMarker = storage.getToken()

        if (
            sessionMarker.isNullOrBlank() ||
            storage.getFirebaseUid() != uid
        ) {
            throw ProfileAccountException(
                "La cuenta no coincide con la sesión guardada."
            )
        }

        val response = api.access()

        if (
            auth.currentUser?.uid != uid ||
            storage.getFirebaseUid() != uid ||
            storage.getToken() != sessionMarker
        ) {
            throw ProfileAccountException(
                "La sesión cambió durante la consulta."
            )
        }

        if (!response.isSuccessful) {
            val message = when (response.code()) {
                401 ->
                    "La sesión no pudo validarse. Vuelve a iniciar sesión."

                403 ->
                    "El servidor no autorizó el acceso de esta cuenta."

                else ->
                    "No se pudo actualizar la información de la cuenta."
            }

            throw ProfileAccountException(message)
        }

        val body = response.body()
            ?: throw ProfileAccountException(
                "El servidor devolvió una respuesta vacía."
            )

        if (
            body.uid != uid ||
            body.emailVerified != true
        ) {
            throw ProfileAccountException(
                "No se pudo confirmar la identidad de la cuenta."
            )
        }

        val role = AppRole.fromValue(body.rol)
            ?: throw ProfileAccountException(
                "El servidor devolvió un rol no reconocido."
            )

        val email = user.email
            ?: throw ProfileAccountException(
                "La cuenta no tiene un correo disponible."
            )

        return ProfileAccount(
            email = email,
            role = role,
            roleChanged = role != AppRole.fromValue(storage.getRol())
        )
    }
}