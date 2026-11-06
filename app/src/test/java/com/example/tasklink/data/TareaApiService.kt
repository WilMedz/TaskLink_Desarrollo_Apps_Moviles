package com.example.tasklink.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface TareaApiService {
    @GET("api/tareas/{seccion}")
    suspend fun obtenerTareasPorSeccion(@Path("seccion") seccion: String): Response<List<Tarea>>

    @POST("api/tareas")
    suspend fun crearTarea(@Body tarea: Tarea): Response<Tarea>
}