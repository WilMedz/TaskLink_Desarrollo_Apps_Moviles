@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.tasklink.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.example.tasklink.data.Tarea
import com.example.tasklink.data.repository.RemoteTareaException
import com.example.tasklink.data.repository.RemoteTareaRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private class FakeRemoteTareaRepository :

    RemoteTareaRepository {

    val tasks = mutableListOf<Tarea>()

    var failure: Exception? = null
    var listGate: CompletableDeferred<Unit>? = null

    var listCalls = 0
    var createCalls = 0
    var deleteCalls = 0
    var listWasCancelled = false
    var updateCalls=0


    override suspend fun listarPorSeccion(
        seccion: String
    ): List<Tarea> {
        listCalls++

        try {
            listGate?.await()
        } catch (exception: CancellationException) {
            listWasCancelled = true
            throw exception
        }

        failure?.let { throw it }

        return tasks.filter {
            it.seccion == seccion
        }
    }

    override suspend fun registrar(tarea: Tarea): Tarea {
        createCalls++

        failure?.let { throw it }

        val created = tarea.copy(
            id = "created-${createCalls}"
        )

        tasks.add(created)

        return created
    }

    override suspend fun actualizar(
        id: String,
        tarea: Tarea
    ): Tarea {
        updateCalls++

        failure?.let { throw it }

        val index = tasks.indexOfFirst {
            it.id == id
        }

        check(index >= 0) {
            "La tarea no existe."
        }

        val updated = tarea.copy(id = id)
        tasks[index] = updated

        return updated
    }

    override suspend fun eliminar(id: String) {
        deleteCalls++

        failure?.let { throw it }

        tasks.removeAll {
            it.id == id
        }
    }
}

class TareaCrudViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private fun tarea(
        id: String? = "task-1",
        seccion: String = "section-1"
    ) = Tarea(
        id = id,
        titulo = "Resolver ejercicios",
        descripcion = "Ejercicios de práctica",
        fechaVencimiento = "2027-12-15",
        curso = "course-1",
        seccion = seccion,
        estado = "PENDIENTE"
    )

    @Test
    fun listar_publishesTasksAndFinishesLoading() = runTest {
        val expected = tarea()

        val repository = FakeRemoteTareaRepository().apply {
            tasks.add(expected)
            tasks.add(
                tarea(
                    id = "other-task",
                    seccion = "section-2"
                )
            )
        }

        val viewModel = TareaCrudViewModel(repository)

        viewModel.listarTareas("section-1")

        assertEquals(true, viewModel.cargando.value)

        advanceUntilIdle()

        assertEquals(
            listOf(expected),
            viewModel.listaTareas.value
        )
        assertEquals(false, viewModel.cargando.value)
        assertNull(viewModel.mensajeError.value)
        assertEquals(1, repository.listCalls)
    }

    @Test
    fun registrar_reportsSuccess() = runTest {
        val repository = FakeRemoteTareaRepository()
        val viewModel = TareaCrudViewModel(repository)

        viewModel.registrarTarea(
            tarea(id = null)
        )

        advanceUntilIdle()

        assertEquals(1, repository.createCalls)
        assertEquals(1, repository.tasks.size)
        assertEquals(
            true,
            viewModel.operacionExitosa.value
        )
        assertEquals(false, viewModel.cargando.value)
        assertNull(viewModel.mensajeError.value)
    }

    @Test
    fun actualizar_reportsSuccessWithoutCreatingAnotherTask() = runTest {
        val original = tarea()

        val repository = FakeRemoteTareaRepository().apply {
            tasks.add(original)
        }

        val viewModel = TareaCrudViewModel(repository)

        viewModel.actualizarTarea(
            id = "task-1",
            tarea = original.copy(
                titulo = "Título actualizado"
            )
        )

        advanceUntilIdle()

        assertEquals(1, repository.updateCalls)
        assertEquals(1, repository.tasks.size)
        assertEquals("task-1", repository.tasks.single().id)
        assertEquals(
            "Título actualizado",
            repository.tasks.single().titulo
        )
        assertEquals(
            true,
            viewModel.operacionExitosa.value
        )
        assertEquals(false, viewModel.cargando.value)
        assertNull(viewModel.mensajeError.value)
    }

    @Test
    fun eliminar_reportsSuccessAndKeepsOtherTasks() = runTest {
        val first = tarea(id = "task-delete")
        val second = tarea(id = "task-keep")

        val repository = FakeRemoteTareaRepository().apply {
            tasks.add(first)
            tasks.add(second)
        }

        val viewModel = TareaCrudViewModel(repository)

        viewModel.eliminarTarea("task-delete")

        advanceUntilIdle()

        assertEquals(listOf(second), repository.tasks)
        assertEquals(1, repository.deleteCalls)
        assertEquals(
            true,
            viewModel.operacionExitosa.value
        )
        assertEquals(false, viewModel.cargando.value)
    }

    @Test
    fun remoteError_isDisplayedWithoutReportingSuccess() = runTest {
        val message = "No tienes permiso para realizar esta operación."

        val repository = FakeRemoteTareaRepository().apply {
            failure = RemoteTareaException(message)
        }

        val viewModel = TareaCrudViewModel(repository)

        viewModel.registrarTarea(tarea(id = null))

        advanceUntilIdle()

        assertEquals(message, viewModel.mensajeError.value)
        assertEquals(
            false,
            viewModel.operacionExitosa.value
        )
        assertEquals(false, viewModel.cargando.value)
        assertTrue(repository.tasks.isEmpty())
    }

    @Test
    fun connectionError_isDisplayedAndAllowsRetry() = runTest {
        val expected = tarea()

        val repository = FakeRemoteTareaRepository().apply {
            tasks.add(expected)
            failure = IOException("Fallo de conexión simulado")
        }

        val viewModel = TareaCrudViewModel(repository)

        viewModel.listarTareas("section-1")

        advanceUntilIdle()

        assertEquals(
            "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo nuevamente.",
            viewModel.mensajeError.value
        )
        assertEquals(false, viewModel.cargando.value)

        repository.failure = null
        viewModel.listarTareas("section-1")

        advanceUntilIdle()

        assertEquals(
            listOf(expected),
            viewModel.listaTareas.value
        )
        assertNull(viewModel.mensajeError.value)
        assertEquals(false, viewModel.cargando.value)
    }

    @Test
    fun validationError_isDisplayed() = runTest {
        val repository = FakeRemoteTareaRepository().apply {
            failure = IllegalArgumentException(
                "Selecciona una sección."
            )
        }

        val viewModel = TareaCrudViewModel(repository)

        viewModel.listarTareas("")

        advanceUntilIdle()

        assertEquals(
            "Selecciona una sección.",
            viewModel.mensajeError.value
        )
        assertEquals(false, viewModel.cargando.value)
    }

    @Test
    fun repeatedRequestWhileLoading_isIgnored() = runTest {
        val gate = CompletableDeferred<Unit>()

        val repository = FakeRemoteTareaRepository().apply {
            listGate = gate
        }

        val viewModel = TareaCrudViewModel(repository)

        viewModel.listarTareas("section-1")

        runCurrent()

        assertEquals(true, viewModel.cargando.value)
        assertEquals(1, repository.listCalls)

        viewModel.listarTareas("section-1")

        runCurrent()

        assertEquals(1, repository.listCalls)

        gate.complete(Unit)

        advanceUntilIdle()

        assertEquals(false, viewModel.cargando.value)
    }

    @Test
    fun clearingViewModel_cancelsRequestWithoutShowingError() = runTest {
        val repository = FakeRemoteTareaRepository().apply {
            listGate = CompletableDeferred()
        }

        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }

        try {
            val viewModel = ViewModelProvider(
                owner,
                TareaCrudViewModel.factory(repository)
            )[TareaCrudViewModel::class.java]

            viewModel.listarTareas("section-1")

            runCurrent()

            assertEquals(true, viewModel.cargando.value)
            assertEquals(1, repository.listCalls)

            owner.viewModelStore.clear()

            advanceUntilIdle()

            assertTrue(repository.listWasCancelled)
            assertNull(viewModel.mensajeError.value)
            assertEquals(false, viewModel.cargando.value)
            assertEquals(
                false,
                viewModel.operacionExitosa.value
            )
        } finally {
            owner.viewModelStore.clear()
        }
    }
}