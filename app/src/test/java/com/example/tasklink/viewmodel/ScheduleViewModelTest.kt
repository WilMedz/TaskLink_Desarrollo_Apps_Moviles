@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.tasklink.viewmodel

import com.example.tasklink.data.model.Course
import com.example.tasklink.data.model.ScheduleBlock
import com.example.tasklink.data.model.SchoolSection
import com.example.tasklink.data.repository.AcademicCatalogRepository
import com.example.tasklink.data.repository.ScheduleRepository
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private class ScheduleTestCatalogRepository :
    AcademicCatalogRepository {

    private val courses = MutableStateFlow(
        listOf(
            Course(
                id = "course-1",
                name = "Matemática"
            )
        )
    )

    private val sections = MutableStateFlow(
        listOf(
            SchoolSection(
                id = "section-1",
                name = "A",
                grade = "Primero de secundaria"
            )
        )
    )

    override fun observeCourses(): Flow<List<Course>> = courses

    override fun observeSections(): Flow<List<SchoolSection>> = sections

    override suspend fun addCourse(name: String) {
        courses.value = courses.value + Course(
            id = "course-${courses.value.size + 1}",
            name = name.trim()
        )
    }

    override suspend fun addSection(name: String, grade: String) {
        sections.value = sections.value + SchoolSection(
            id = "section-${sections.value.size + 1}",
            name = name.trim(),
            grade = grade.trim()
        )
    }
}

private class ScheduleTestRepository(
    initialBlocks: List<ScheduleBlock> = emptyList()
) : ScheduleRepository {

    private val blocks = MutableStateFlow(initialBlocks)

    var addCalls = 0
    var failOnSave = false
    var validationError: String? = null

    override fun observeBlocks(): Flow<List<ScheduleBlock>> = blocks

    override suspend fun addBlock(block: ScheduleBlock) {
        addCalls++

        validationError?.let {
            throw IllegalArgumentException(it)
        }

        if (failOnSave) {
            throw IllegalStateException("Error de almacenamiento simulado")
        }

        blocks.value = blocks.value + block
    }
}

class ScheduleViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun completeValidForm(viewModel: ScheduleViewModel) {
        viewModel.onCourseSelected("course-1")
        viewModel.onSectionSelected("section-1")
        viewModel.onDaySelected(DayOfWeek.MONDAY)
        viewModel.onStartTimeChanged("08:00")
        viewModel.onEndTimeChanged("09:00")
    }

    @Test
    fun initialData_isLoadedFromRepositories() = runTest {
        val block = ScheduleBlock(
            id = "block-1",
            courseId = "course-1",
            sectionId = "section-1",
            day = DayOfWeek.MONDAY,
            startTime = LocalTime.of(8, 0),
            endTime = LocalTime.of(9, 0)
        )

        val viewModel = ScheduleViewModel(
            catalogRepository = ScheduleTestCatalogRepository(),
            scheduleRepository = ScheduleTestRepository(listOf(block))
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertEquals("Matemática", state.courses.single().name)
        assertEquals("A", state.sections.single().name)
        assertEquals(listOf(block), state.blocks)
    }

    @Test
    fun addCourse_updatesCatalogAndClearsField() = runTest {
        val viewModel = ScheduleViewModel(
            ScheduleTestCatalogRepository(),
            ScheduleTestRepository()
        )

        advanceUntilIdle()

        viewModel.onCourseNameChanged("Comunicación")
        viewModel.addCourse()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(2, state.courses.size)
        assertTrue(state.courses.any { it.name == "Comunicación" })
        assertEquals("", state.courseName)
        assertFalse(state.isSaving)
        assertEquals("Curso registrado.", state.message)
    }

    @Test
    fun addSection_updatesCatalogAndClearsFields() = runTest {
        val viewModel = ScheduleViewModel(
            ScheduleTestCatalogRepository(),
            ScheduleTestRepository()
        )

        advanceUntilIdle()

        viewModel.onSectionNameChanged("B")
        viewModel.onGradeChanged("Segundo de secundaria")
        viewModel.addSection()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(2, state.sections.size)
        assertTrue(
            state.sections.any {
                it.name == "B" && it.grade == "Segundo de secundaria"
            }
        )
        assertEquals("", state.sectionName)
        assertEquals("", state.grade)
        assertFalse(state.isSaving)
        assertEquals("Sección registrada.", state.message)
    }

    @Test
    fun missingCourse_preventsSavingBlock() = runTest {
        val repository = ScheduleTestRepository()
        val viewModel = ScheduleViewModel(
            ScheduleTestCatalogRepository(),
            repository
        )

        advanceUntilIdle()

        viewModel.addBlock()
        advanceUntilIdle()

        assertEquals(0, repository.addCalls)
        assertEquals(
            "Selecciona un curso registrado.",
            viewModel.uiState.value.message
        )
    }

    @Test
    fun missingSection_preventsSavingBlock() = runTest {
        val repository = ScheduleTestRepository()
        val viewModel = ScheduleViewModel(
            ScheduleTestCatalogRepository(),
            repository
        )

        advanceUntilIdle()

        viewModel.onCourseSelected("course-1")
        viewModel.addBlock()

        advanceUntilIdle()

        assertEquals(0, repository.addCalls)
        assertEquals(
            "Selecciona una sección registrada.",
            viewModel.uiState.value.message
        )
    }

    @Test
    fun invalidHours_preventSavingBlock() = runTest {
        val repository = ScheduleTestRepository()
        val viewModel = ScheduleViewModel(
            ScheduleTestCatalogRepository(),
            repository
        )

        advanceUntilIdle()

        completeValidForm(viewModel)

        listOf("25:00", "08:60", "8:00", "texto").forEach { invalid ->
            viewModel.onStartTimeChanged(invalid)
            viewModel.addBlock()

            advanceUntilIdle()

            assertEquals(0, repository.addCalls)
            assertEquals(
                "Ingresa horas válidas en formato HH:mm, por ejemplo 08:00.",
                viewModel.uiState.value.message
            )
        }
    }

    @Test
    fun validBlock_isSavedOnceAndTimeFieldsAreCleared() = runTest {
        val repository = ScheduleTestRepository()
        val viewModel = ScheduleViewModel(
            ScheduleTestCatalogRepository(),
            repository
        )

        advanceUntilIdle()

        completeValidForm(viewModel)

        viewModel.addBlock()

        // Un segundo clic durante el guardado no duplica la solicitud.
        viewModel.addBlock()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        val saved = state.blocks.single()

        assertEquals(1, repository.addCalls)
        assertTrue(saved.id.isNotBlank())
        assertEquals("course-1", saved.courseId)
        assertEquals("section-1", saved.sectionId)
        assertEquals(DayOfWeek.MONDAY, saved.day)
        assertEquals(LocalTime.of(8, 0), saved.startTime)
        assertEquals(LocalTime.of(9, 0), saved.endTime)
        assertEquals("", state.startTime)
        assertEquals("", state.endTime)
        assertFalse(state.isSaving)
        assertEquals("Horario registrado.", state.message)
    }

    @Test
    fun repositoryValidationError_isShownWithoutClearingForm() = runTest {
        val error = "La sección ya tiene una clase en ese horario."

        val repository = ScheduleTestRepository().apply {
            validationError = error
        }

        val viewModel = ScheduleViewModel(
            ScheduleTestCatalogRepository(),
            repository
        )

        advanceUntilIdle()

        completeValidForm(viewModel)
        viewModel.addBlock()

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertTrue(state.blocks.isEmpty())
        assertEquals("08:00", state.startTime)
        assertEquals("09:00", state.endTime)
        assertFalse(state.isSaving)
        assertEquals(error, state.message)
    }

    @Test
    fun storageFailure_preservesFormAndAllowsRetry() = runTest {
        val repository = ScheduleTestRepository().apply {
            failOnSave = true
        }

        val viewModel = ScheduleViewModel(
            ScheduleTestCatalogRepository(),
            repository
        )

        advanceUntilIdle()

        completeValidForm(viewModel)
        viewModel.addBlock()

        advanceUntilIdle()

        val failedState = viewModel.uiState.value

        assertTrue(failedState.blocks.isEmpty())
        assertEquals("08:00", failedState.startTime)
        assertEquals("09:00", failedState.endTime)
        assertFalse(failedState.isSaving)
        assertEquals(
            "No se pudo guardar. Inténtalo nuevamente.",
            failedState.message
        )

        repository.failOnSave = false
        viewModel.addBlock()

        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.blocks.size)
        assertEquals(
            "Horario registrado.",
            viewModel.uiState.value.message
        )
    }
}