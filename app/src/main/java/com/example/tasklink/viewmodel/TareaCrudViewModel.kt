package com.example.tasklink.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.Tarea
import com.example.tasklink.data.repository.RemoteTareaException
import com.example.tasklink.data.repository.RemoteTareaRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class TareaCrudViewModel(
    private val repository: RemoteTareaRepository
) : ViewModel() {

    private val _cargando = MutableLiveData(false)
    val cargando: LiveData<Boolean> = _cargando

    private val _mensajeError = MutableLiveData<String>()
    val mensajeError: LiveData<String> = _mensajeError

    private val _listaTareas =
        MutableLiveData<List<Tarea>>(emptyList())

    val listaTareas: LiveData<List<Tarea>> = _listaTareas

    private val _operacionExitosa = MutableLiveData(false)
    val operacionExitosa: LiveData<Boolean> = _operacionExitosa

    fun listarTareas(seccion: String) {
        ejecutarOperacion {
            _listaTareas.value = repository.listarPorSeccion(seccion)
        }
    }

    fun registrarTarea(tarea: Tarea) {
        ejecutarOperacion {
            repository.registrar(tarea)
            _operacionExitosa.value = true
        }
    }

    fun eliminarTarea(id: String) {
        ejecutarOperacion {
            repository.eliminar(id)
            _operacionExitosa.value = true
        }
    }

    fun actualizarTarea(
        id: String,
        tarea: Tarea
    ) {
        ejecutarOperacion {
            repository.actualizar(id, tarea)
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
        if (_cargando.value == true) return

        _cargando.value = true
        _mensajeError.value = null
        _operacionExitosa.value = false

        viewModelScope.launch {
            try {
                operacion()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: RemoteTareaException) {
                _mensajeError.value = exception.message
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

    companion object {
        fun factory(
            repository: RemoteTareaRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TareaCrudViewModel(repository)
            }
        }
    }
}