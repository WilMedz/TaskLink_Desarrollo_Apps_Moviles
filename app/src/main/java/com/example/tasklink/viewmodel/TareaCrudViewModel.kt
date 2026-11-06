package com.example.tasklink.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklink.data.Tarea
import com.example.tasklink.data.TareaApiService
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

class TareaCrudViewModel : ViewModel() {

    private val apiService = Retrofit.Builder()
        .baseUrl("https://backend.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(TareaApiService::class.java)

    private val _cargando = MutableLiveData<Boolean>()
    val cargando: LiveData<Boolean> get() = _cargando

    private val _mensajeError = MutableLiveData<String>()
    val mensajeError: LiveData<String> get() = _mensajeError

    private val _listaTareas = MutableLiveData<List<Tarea>>()
    val listaTareas: LiveData<List<Tarea>> get() = _listaTareas

    private val _operacionExitosa = MutableLiveData<Boolean>()
    val operacionExitosa: LiveData<Boolean> get() = _operacionExitosa

    // Operación GET: Listar tareas por sección
    fun listarTareas(seccion: String) {
        viewModelScope.launch {
            _cargando.value = true
            try {
                val response = apiService.obtenerTareasPorSeccion(seccion)
                if (response.isSuccessful) {
                    _listaTareas.value = response.body() ?: emptyList()
                } else {
                    _mensajeError.value = "Error del servidor: ${response.code()}"
                }
            } catch (e: IOException) {
                _mensajeError.value = "Sin conexión a Internet. Verifique su red."
            } catch (e: Exception) {
                _mensajeError.value = "Error inesperado: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    // Operación POST: Registrar una nueva tarea
    fun registrarTarea(tarea: Tarea) {
        viewModelScope.launch {
            _cargando.value = true
            try {
                val response = apiService.crearTarea(tarea)
                if (response.isSuccessful) {
                    _operacionExitosa.value = true
                } else {
                    _mensajeError.value = "No se pudo registrar la tarea: ${response.code()}"
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    // Operación DELETE: Eliminar una tarea por su ID
    fun eliminarTarea(id: String) {
        viewModelScope.launch {
            _cargando.value = true
            try {
                val response = apiService.eliminarTarea(id)
                if (response.isSuccessful) {
                    _operacionExitosa.value = true
                } else {
                    _mensajeError.value = "No se pudo eliminar: ${response.code()}"
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }
}