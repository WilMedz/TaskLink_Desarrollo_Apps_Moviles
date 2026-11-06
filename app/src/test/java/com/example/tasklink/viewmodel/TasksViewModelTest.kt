package com.example.tasklink.viewmodel

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

import org.junit.Test

class TasksViewModelTest {

    @Test
    fun blankTitle_doesNotAddTask() {
        val viewModel = TasksViewModel()

        viewModel.onTitleChanged("   ")
        viewModel.onDueDateChanged(
            LocalDate.now().plusDays(1).toString()
        )

        viewModel.addTask()

        val state = viewModel.uiState.value

        assertNotNull(state.titleError)
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun titleOver120Characters_doesNotAddTask() {
        val viewModel = TasksViewModel()

        viewModel.onTitleChanged("A".repeat(121))
        viewModel.onDueDateChanged(
            LocalDate.now().plusDays(1).toString()
        )

        viewModel.addTask()

        val state = viewModel.uiState.value

        assertNotNull(state.titleError)
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun impossibleDate_doesNotAddTask() {
        val viewModel = TasksViewModel()

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged("2027-02-30")

        viewModel.addTask()

        val state = viewModel.uiState.value

        assertNotNull(state.dueDateError)
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun pastDate_doesNotAddTask() {
        val viewModel = TasksViewModel()

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged(
            LocalDate.now().minusDays(1).toString()
        )

        viewModel.addTask()

        val state = viewModel.uiState.value

        assertNotNull(state.dueDateError)
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun validTask_isAddedAndFormIsCleared() {
        val viewModel = TasksViewModel()
        val dueDate = LocalDate.now().plusDays(7)

        viewModel.onTitleChanged("  Resolver ejercicios  ")
        viewModel.onDueDateChanged(dueDate.toString())

        viewModel.addTask()

        val state = viewModel.uiState.value

        assertEquals(1, state.tasks.size)
        assertEquals(
            "Resolver ejercicios",
            state.tasks.single().title
        )
        assertEquals(dueDate, state.tasks.single().dueDate)
        assertFalse(state.tasks.single().id.isBlank())

        assertEquals("", state.title)
        assertEquals("", state.dueDate)
        assertNull(state.titleError)
        assertNull(state.dueDateError)

        // Volver a pulsar con el formulario vacío no duplica la tarea.
        viewModel.addTask()

        assertEquals(1, viewModel.uiState.value.tasks.size)
        assertNotNull(viewModel.uiState.value.titleError)
    }
}