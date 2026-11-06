package com.example.tasklink.data

data class Tarea(
    val id: String?,
    val titulo: String,
    val descripcion: String,
    val fechaVencimiento: String,
    val curso: String,
    val seccion: String,
    val estado: String
)