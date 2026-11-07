@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.tasklink.viewmodel

import com.example.tasklink.data.model.AcademicTask
import com.example.tasklink.data.model.Course
import com.example.tasklink.data.model.SchoolSection
import com.example.tasklink.data.repository.AcademicCatalogRepository
import com.example.tasklink.data.repository.TaskRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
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

        tasks.value = tasks.value.map {
            if (it.id == task.id) task else it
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

private class TaskTestCatalogRepository :
    AcademicCatalogRepository {

    override fun observeCourses(): Flow<List<Course>> =
        MutableStateFlow(
            listOf(
                Course("course-1", "Matemática"),
                Course("course-2", "Comunicación")
            )
        )

    override fun observeSections(): Flow<List<SchoolSection>> =
        MutableStateFlow(
            listOf(
                SchoolSection(
                    "section-1",
                    "A",
                    "Primero de secundaria"
                ),
                SchoolSection(
                    "section-2",
                    "B",
                    "Segundo de secundaria"
                )
            )
        )

    override suspend fun addCourse(name: String) {
        error("Esta prueba no modifica el catálogo.")
    }

    override suspend fun addSection(name: String, grade: String) {
        error("Esta prueba no modifica el catálogo.")
    }
}

class TasksViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun TestScope.createTasksViewModel(
        repository: TaskRepository
    ): TasksViewModel {
        val viewModel = TasksViewModel(
            repository,
            TaskTestCatalogRepository()
        )

        advanceUntilIdle()

        viewModel.onCourseSelected("course-1")
        viewModel.onSectionSelected("section-1")

        return viewModel
    }

    private fun assignedTask(
        id: String = "task-1"
    ) = AcademicTask(
        id = id,
        title = "Título original",
        dueDate = LocalDate.now().plusDays(7),
        courseId = "course-1",
        sectionId = "section-1"
    )

    @Test
    fun blankTitle_doesNotAddTask() = runTest {
        val viewModel = createTasksViewModel(FakeTaskRepository())

        viewModel.onTitleChanged("   ")
        viewModel.onDueDateChanged(
            LocalDate.now().plusDays(1).toString()
        )
        viewModel.addTask()

        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.titleError)
        assertTrue(viewModel.uiState.value.tasks.isEmpty())
    }

    @Test
    fun titleOver120Characters_doesNotAddTask() = runTest {
        val viewModel = createTasksViewModel(FakeTaskRepository())

        viewModel.onTitleChanged("A".repeat(121))
        viewModel.onDueDateChanged(
            LocalDate.now().plusDays(1).toString()
        )
        viewModel.addTask()

        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.titleError)
        assertTrue(viewModel.uiState.value.tasks.isEmpty())
    }

    @Test
    fun impossibleDate_doesNotAddTask() = runTest {
        val viewModel = createTasksViewModel(FakeTaskRepository())

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged("2027-02-30")
        viewModel.addTask()

        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.dueDateError)
        assertTrue(viewModel.uiState.value.tasks.isEmpty())
    }

    @Test
    fun pastDate_doesNotAddTask() = runTest {
        val viewModel = createTasksViewModel(FakeTaskRepository())

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged(
            LocalDate.now().minusDays(1).toString()
        )
        viewModel.addTask()

        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.dueDateError)
        assertTrue(viewModel.uiState.value.tasks.isEmpty())
    }

    @Test
    fun validTask_isAddedAndFormIsCleared() = runTest {
        val viewModel = createTasksViewModel(FakeTaskRepository())
        val dueDate = LocalDate.now().plusDays(7)

        viewModel.onTitleChanged("  Resolver ejercicios  ")
        viewModel.onDueDateChanged(dueDate.toString())

        viewModel.addTask()
        viewModel.addTask()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        val task = state.tasks.single()

        assertEquals("Resolver ejercicios", task.title)
        assertEquals(dueDate, task.dueDate)
        assertEquals("course-1", task.courseId)
        assertEquals("section-1", task.sectionId)
        assertFalse(task.id.isBlank())
        assertFalse(state.isSaving)
        assertEquals("", state.title)
        assertEquals("", state.dueDate)
        assertNull(state.titleError)
        assertNull(state.dueDateError)
        assertNull(state.selectedCourseId)
        assertNull(state.selectedSectionId)
        assertEquals("Tarea guardada.", state.message)
    }

    @Test
    fun existingTasks_areLoadedFromRepository() = runTest {
        val task = assignedTask()

        val viewModel = createTasksViewModel(
            FakeTaskRepository(listOf(task))
        )

        assertEquals(listOf(task), viewModel.uiState.value.tasks)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun failedSave_preservesFormAndShowsError() = runTest {
        val repository = FakeTaskRepository().apply {
            failOnSave = true
        }

        val viewModel = createTasksViewModel(repository)
        val date = LocalDate.now().plusDays(1).toString()

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged(date)
        viewModel.addTask()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals("Resolver ejercicios", state.title)
        assertEquals(date, state.dueDate)
        assertEquals("course-1", state.selectedCourseId)
        assertEquals("section-1", state.selectedSectionId)
        assertTrue(state.tasks.isEmpty())
        assertFalse(state.isSaving)
        assertEquals(
            "No se pudo guardar. Inténtalo nuevamente.",
            state.message
        )
    }

    @Test
    fun editingTask_updatesWithoutDuplicating() = runTest {
        val original = assignedTask("task-edit").copy(
            courseId = "course-2",
            sectionId = "section-2"
        )

        val viewModel = createTasksViewModel(
            FakeTaskRepository(listOf(original))
        )

        viewModel.startEditing(original)
        viewModel.onTitleChanged("Título actualizado")
        viewModel.addTask()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        val saved = state.tasks.single()

        assertEquals(original.id, saved.id)
        assertEquals("Título actualizado", saved.title)
        assertEquals("course-2", saved.courseId)
        assertEquals("section-2", saved.sectionId)
        assertNull(state.editingTaskId)
        assertEquals("", state.title)
        assertEquals("Tarea actualizada.", state.message)
    }

    @Test
    fun cancelEditing_preservesOriginalTask() = runTest {
        val original = assignedTask("task-cancel")

        val viewModel = createTasksViewModel(
            FakeTaskRepository(listOf(original))
        )

        viewModel.startEditing(original)
        viewModel.onTitleChanged("Cambio sin guardar")
        viewModel.cancelEditing()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(listOf(original), state.tasks)
        assertNull(state.editingTaskId)
        assertEquals("", state.title)
        assertEquals("", state.dueDate)
        assertNull(state.selectedCourseId)
        assertNull(state.selectedSectionId)
    }

    @Test
    fun cancelDeletion_doesNotRemoveTask() = runTest {
        val task = assignedTask("task-keep")

        val viewModel = createTasksViewModel(
            FakeTaskRepository(listOf(task))
        )

        viewModel.requestDeletion(task)

        assertEquals(task, viewModel.uiState.value.pendingDeletion)
        assertEquals(listOf(task), viewModel.uiState.value.tasks)

        viewModel.cancelDeletion()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingDeletion)
        assertEquals(listOf(task), viewModel.uiState.value.tasks)
    }

    @Test
    fun confirmDeletion_removesOnlySelectedTask() = runTest {
        val first = assignedTask("task-delete")
        val second = assignedTask("task-keep")

        val viewModel = createTasksViewModel(
            FakeTaskRepository(listOf(first, second))
        )

        viewModel.requestDeletion(first)
        viewModel.confirmDeletion()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(listOf(second), state.tasks)
        assertNull(state.pendingDeletion)
        assertFalse(state.isSaving)
        assertEquals("Tarea eliminada.", state.message)
    }

    @Test
    fun missingAssignments_preventSaving() = runTest {
        val viewModel = TasksViewModel(
            FakeTaskRepository(),
            TaskTestCatalogRepository()
        )

        advanceUntilIdle()

        viewModel.onTitleChanged("Resolver ejercicios")
        viewModel.onDueDateChanged(
            LocalDate.now().plusDays(1).toString()
        )
        viewModel.addTask()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertTrue(state.tasks.isEmpty())
        assertEquals(
            "Selecciona un curso registrado.",
            state.courseError
        )
        assertEquals(
            "Selecciona una sección registrada.",
            state.sectionError
        )
    }

    @Test
    fun legacyTask_canBeAssignedWithoutCreatingAnotherTask() = runTest {
        val legacy = AcademicTask(
            id = "legacy-task",
            title = "Tarea anterior",
            dueDate = LocalDate.now().plusDays(7)
        )

        val viewModel = createTasksViewModel(
            FakeTaskRepository(listOf(legacy))
        )

        viewModel.startEditing(legacy)

        assertNull(viewModel.uiState.value.selectedCourseId)
        assertNull(viewModel.uiState.value.selectedSectionId)

        viewModel.onCourseSelected("course-2")
        viewModel.onSectionSelected("section-2")
        viewModel.addTask()

        advanceUntilIdle()

        val saved = viewModel.uiState.value.tasks.single()

        assertEquals(legacy.id, saved.id)
        assertEquals("course-2", saved.courseId)
        assertEquals("section-2", saved.sectionId)
    }
}