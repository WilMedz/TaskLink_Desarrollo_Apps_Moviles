@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.tasklink.viewmodel

import com.example.tasklink.data.model.AcademicTask
import com.example.tasklink.data.repository.TaskRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeTaskRepository(
    initialTasks: List<AcademicTask> = emptyList()
) : TaskRepository {

    private val tasks = MutableStateFlow(initialTasks)

    var failOnSave = false

    override fun observeTasks(): Flow<List<AcademicTask>> = tasks

    override suspend fun addTask(task: AcademicTask) {
        if (failOnSave) {
            throw IllegalStateException("Fallo de guardado simulado")
        }

        tasks.value = tasks.value + task
    }

    override suspend fun updateTask(task: AcademicTask) {
        check(tasks.value.any { it.id == task.id }) {
            "La tarea no existe."
        }

        tasks.value = tasks.value.map { current ->
            if (current.id == task.id) task else current
        }
    }

    override suspend fun deleteTask(taskId: String) {
        check(tasks.value.any { it.id == taskId }) {
            "La tarea no existe."
        }

        tasks.value = tasks.value.filterNot {
            it.id == taskId
        }
    }
}

class TasksViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun blankTitle_doesNotAddTask() = runTest {
        val viewModel = TasksViewModel(FakeTaskRepository())

        viewModel.onTitleChanged("   ")
        viewModel.onDueDateChanged(
            LocalDate.now().plusDays(1).toString()
        )

        viewModel.addTask()
        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertNotNull(state.titleError)
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun titleOver120Characters_doesNotAddTask() = runTest {
        val viewModel = TasksViewModel(FakeTaskRepository())

        viewModel.onTitleChanged("A".repeat(121))
        viewModel.onDueDateChanged(
            LocalDate.now().plusDays(1).toString()
        )

        viewModel.addTask()
        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertNotNull(state.titleError)
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun impossibleDate_doesNotAddTask() = runTest {
        val viewModel = TasksViewModel(FakeTaskRepository())

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged("2030-02-30")

        viewModel.addTask()
        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertNotNull(state.dueDateError)
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun pastDate_doesNotAddTask() = runTest {
        val viewModel = TasksViewModel(FakeTaskRepository())

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged(
            LocalDate.now().minusDays(1).toString()
        )

        viewModel.addTask()
        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertNotNull(state.dueDateError)
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun validTask_isAddedAndFormIsCleared() = runTest {
        val viewModel = TasksViewModel(FakeTaskRepository())
        val dueDate = LocalDate.now().plusDays(7)

        viewModel.onTitleChanged("  Resolver ejercicios  ")
        viewModel.onDueDateChanged(dueDate.toString())

        viewModel.addTask()

        // Otro clic durante el guardado no debe duplicar la operación.
        viewModel.addTask()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(1, state.tasks.size)
        assertEquals("Resolver ejercicios", state.tasks.single().title)
        assertEquals(dueDate, state.tasks.single().dueDate)

        assertFalse(state.tasks.single().id.isBlank())
        assertFalse(state.isSaving)

        assertEquals("", state.title)
        assertEquals("", state.dueDate)
        assertNull(state.titleError)
        assertNull(state.dueDateError)
        assertEquals("Tarea guardada.", state.message)
    }

    @Test
    fun existingTasks_areLoadedFromRepository() = runTest {
        val task = AcademicTask(
            id = "task-1",
            title = "Leer un capítulo",
            dueDate = LocalDate.now().plusDays(1)
        )

        val repository = FakeTaskRepository(listOf(task))
        val viewModel = TasksViewModel(repository)

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(listOf(task), state.tasks)
        assertFalse(state.isLoading)
    }

    @Test
    fun failedSave_preservesFormAndShowsError() = runTest {
        val repository = FakeTaskRepository().apply {
            failOnSave = true
        }

        val viewModel = TasksViewModel(repository)
        val date = LocalDate.now().plusDays(1).toString()

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged(date)

        viewModel.addTask()
        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals("Resolver ejercicios", state.title)
        assertEquals(date, state.dueDate)
        assertTrue(state.tasks.isEmpty())
        assertFalse(state.isSaving)
        assertEquals(
            "No se pudo guardar. Inténtalo nuevamente.",
            state.message
        )
    }


    @Test
    fun editingTask_updatesWithoutDuplicating() = runTest {
        val original = AcademicTask(
            id = "task-edit",
            title = "Título original",
            dueDate = LocalDate.now().plusDays(7)
        )

        val repository = FakeTaskRepository(listOf(original))
        val viewModel = TasksViewModel(repository)

        advanceUntilIdle()

        viewModel.startEditing(original)
        viewModel.onTitleChanged("Título actualizado")
        viewModel.addTask()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(1, state.tasks.size)
        assertEquals(original.id, state.tasks.single().id)
        assertEquals(
            "Título actualizado",
            state.tasks.single().title
        )
        assertNull(state.editingTaskId)
        assertEquals("", state.title)
        assertEquals("Tarea actualizada.", state.message)
    }

    @Test
    fun cancelEditing_preservesOriginalTask() = runTest {
        val original = AcademicTask(
            id = "task-cancel",
            title = "Título original",
            dueDate = LocalDate.now().plusDays(7)
        )

        val repository = FakeTaskRepository(listOf(original))
        val viewModel = TasksViewModel(repository)

        advanceUntilIdle()

        viewModel.startEditing(original)
        viewModel.onTitleChanged("Cambio sin guardar")
        viewModel.cancelEditing()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(listOf(original), state.tasks)
        assertNull(state.editingTaskId)
        assertEquals("", state.title)
        assertEquals("", state.dueDate)
    }

    @Test
    fun cancelDeletion_doesNotRemoveTask() = runTest {
        val task = AcademicTask(
            id = "task-keep",
            title = "Conservar",
            dueDate = LocalDate.now().plusDays(7)
        )

        val repository = FakeTaskRepository(listOf(task))
        val viewModel = TasksViewModel(repository)

        advanceUntilIdle()

        viewModel.requestDeletion(task)

        assertEquals(
            task,
            viewModel.uiState.value.pendingDeletion
        )
        assertEquals(
            listOf(task),
            viewModel.uiState.value.tasks
        )

        viewModel.cancelDeletion()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingDeletion)
        assertEquals(
            listOf(task),
            viewModel.uiState.value.tasks
        )
    }

    @Test
    fun confirmDeletion_removesOnlySelectedTask() = runTest {
        val first = AcademicTask(
            id = "task-delete",
            title = "Eliminar",
            dueDate = LocalDate.now().plusDays(7)
        )

        val second = AcademicTask(
            id = "task-keep",
            title = "Conservar",
            dueDate = LocalDate.now().plusDays(8)
        )

        val repository = FakeTaskRepository(listOf(first, second))
        val viewModel = TasksViewModel(repository)

        advanceUntilIdle()

        viewModel.requestDeletion(first)
        viewModel.confirmDeletion()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(listOf(second), state.tasks)
        assertNull(state.pendingDeletion)
        assertFalse(state.isSaving)
        assertEquals("Tarea eliminada.", state.message)
    }



}