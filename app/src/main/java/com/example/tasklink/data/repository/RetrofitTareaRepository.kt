package com.example.tasklink.data.repository

import com.example.tasklink.data.Tarea
import com.example.tasklink.data.TareaApiService
import retrofit2.Response

class RetrofitTareaRepository(
    private val apiService: TareaApiService
) : RemoteTareaRepository {

    override suspend fun listarPorSeccion(
        seccion: String
    ): List<Tarea> {
        val cleanSection = seccion.trim()

        require(cleanSection.isNotBlank()) {
            "Selecciona una sección."
        }

        val response = apiService.obtenerTareasPorSeccion(
            cleanSection
        )

        checkResponse(response)

        return response.body()
            ?: throw RemoteTareaException(
                "El servidor no devolvió una lista de tareas válida."
            )
    }

    override suspend fun registrar(tarea: Tarea): Tarea {
        val cleanTitle = tarea.titulo.trim()

        require(cleanTitle.isNotBlank()) {
            "Ingresa el título de la tarea."
        }

        val response = apiService.crearTarea(
            tarea.copy(titulo = cleanTitle)
        )

        checkResponse(response)

        return response.body()
            ?: throw RemoteTareaException(
                "El servidor no devolvió la tarea registrada."
            )
    }

    override suspend fun actualizar(
        id: String,
        tarea: Tarea
    ): Tarea {
        val cleanId = id.trim()
        val cleanTitle = tarea.titulo.trim()

        require(cleanId.isNotBlank()) {
            "No se pudo identificar la tarea."
        }

        require(cleanTitle.isNotBlank()) {
            "Ingresa el título de la tarea."
        }

        require(tarea.id == null || tarea.id == cleanId) {
            "El identificador de la tarea no coincide."
        }

        val response = apiService.actualizarTarea(
            id = cleanId,
            tarea = tarea.copy(
                id = cleanId,
                titulo = cleanTitle
            )
        )

        checkResponse(response)

        val updated = response.body()
            ?: throw RemoteTareaException(
                "El servidor no devolvió la tarea actualizada."
            )

        if (updated.id != cleanId) {
            throw RemoteTareaException(
                "La respuesta del servidor no corresponde a la tarea solicitada."
            )
        }

        return updated
    }

    override suspend fun eliminar(id: String) {
        val cleanId = id.trim()

        require(cleanId.isNotBlank()) {
            "No se pudo identificar la tarea."
        }

        val response = apiService.eliminarTarea(cleanId)

        checkResponse(response)
    }

    private fun checkResponse(response: Response<*>) {
        if (response.isSuccessful) return

        val message = when (response.code()) {
            401 ->
                "Tu sesión no es válida. Inicia sesión nuevamente."

            403 ->
                "No tienes permiso para realizar esta operación."

            404 ->
                "No se encontró el recurso solicitado."

            409 ->
                "La operación entra en conflicto con los datos existentes."

            422 ->
                "El servidor rechazó los datos. Revisa el formulario."

            in 500..599 ->
                "El servidor no está disponible. Inténtalo más tarde."

            else ->
                "No se pudo completar la solicitud."
        }

        throw RemoteTareaException(message)
    }
}