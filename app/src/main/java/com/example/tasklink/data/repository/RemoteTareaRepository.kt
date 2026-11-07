package com.example.tasklink.data.repository

import com.example.tasklink.data.Tarea

interface RemoteTareaRepository {

    suspend fun listarPorSeccion(seccion: String): List<Tarea>

    suspend fun registrar(tarea: Tarea): Tarea

    suspend fun eliminar(id: String)

    suspend fun actualizar(
        id: String,
        tarea: Tarea
    ): Tarea
}

class RemoteTareaException(
    message: String
) : Exception(message)