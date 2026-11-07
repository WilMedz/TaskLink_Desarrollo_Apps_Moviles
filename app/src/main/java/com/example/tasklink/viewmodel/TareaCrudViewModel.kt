package com.example.tasklink.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklink.TaskLinkApp
import com.example.tasklink.data.Tarea
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class TareaCrudViewModel : ViewModel() {

    private val apiService = TaskLinkApp.get().tareasApi()

    private val _cargando = MutableLiveData(false)
    val cargando: LiveData<Boolean> = _cargando

    private val _mensajeError = MutableLiveData<String>()
    val mensajeError: LiveData<String> = _mensajeError

    private val _listaTareas = MutableLiveData<List<Tarea>>(emptyList())
    val listaTareas: LiveData<List<Tarea>> = _listaTareas

    private val _operacionExitosa = MutableLiveData(false)
    val operacionExitosa: LiveData<Boolean> = _operacionExitosa

    fun listarTareas(seccion: String) {
        ejecutarOperacion {
            val cleanSection = seccion.trim()

            require(cleanSection.isNotBlank()) {
                "Selecciona una sección."
            }

            val response = apiService.obtenerTareasPorSeccion(
                cleanSection
            )

            if (!response.isSuccessful) {
                mostrarErrorHttp(response.code())
                return@ejecutarOperacion
            }

            val tareas = response.body()

            if (tareas == null) {
                _mensajeError.value =
                    "El servidor no devolvió una lista de tareas válida."
                return@ejecutarOperacion
            }

            _listaTareas.value = tareas
        }
    }

    fun registrarTarea(tarea: Tarea) {
        ejecutarOperacion {
            require(tarea.titulo.isNotBlank()) {
                "Ingresa el título de la tarea."
            }

            val response = apiService.crearTarea(tarea)

            if (!response.isSuccessful) {
                mostrarErrorHttp(response.code())
                return@ejecutarOperacion
            }

            val tareaCreada = response.body()

            if (tareaCreada == null) {
                _mensajeError.value =
                    "El servidor no devolvió la tarea registrada."
                return@ejecutarOperacion
            }

            _operacionExitosa.value = true
        }
    }

    fun eliminarTarea(id: String) {
        ejecutarOperacion {
            val cleanId = id.trim()

            require(cleanId.isNotBlank()) {
                "No se pudo identificar la tarea."
            }

            val response = apiService.eliminarTarea(cleanId)

            if (!response.isSuccessful) {
                mostrarErrorHttp(response.code())
                return@ejecutarOperacion
            }

            // DELETE puede responder correctamente sin cuerpo.
            _operacionExitosa.value = true
        }
    }

    fun limpiarResultado() {
        _mensajeError.value = null
        _operacionExitosa.value = false
    }

    private fun ejecutarOperacion(
        operacion: suspend () -> Unit
    ) {
        // Evita solicitudes simultáneas desde este ViewModel.
        if (_cargando.value == true) return

        _cargando.value = true
        _mensajeError.value = null
        _operacionExitosa.value = false

        viewModelScope.launch {
            try {
                operacion()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: IllegalArgumentException) {
                _mensajeError.value =
                    exception.message ?: "Revisa los datos ingresados."
            } catch (_: IOException) {
                _mensajeError.value =
                    "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo nuevamente."
            } catch (_: Exception) {
                _mensajeError.value =
                    "No se pudo completar la operación."
            } finally {
                _cargando.value = false
            }
        }
    }

    private fun mostrarErrorHttp(code: Int) {
        _mensajeError.value = when (code) {
            401 -> "Tu sesión no es válida. Inicia sesión nuevamente."
            403 -> "No tienes permiso para realizar esta operación."
            404 -> "No se encontró el recurso solicitado."
            409 -> "La operación entra en conflicto con los datos existentes."
            422 -> "El servidor rechazó los datos. Revisa el formulario."
            in 500..599 ->
                "El servidor no está disponible. Inténtalo más tarde."

            else -> "No se pudo completar la solicitud."
        }
    }
}