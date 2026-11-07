package com.example.tasklink.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface TareaApiService {

    @GET("tareas/seccion")
    suspend fun obtenerTareasPorSeccion(
        @Query("seccion") seccion: String
    ): Response<List<Tarea>>

    @POST("tareas")
    suspend fun crearTarea(
        @Body tarea: Tarea
    ): Response<Tarea>

    @DELETE("tareas/{id}")
    suspend fun eliminarTarea(
        @Path("id") id: String
    ): Response<Void>

    @PUT("tareas/{id}")
    suspend fun actualizarTarea(
        @Path("id") id: String,
        @Body tarea: Tarea
    ): Response<Tarea>
}