package com.example.tasklink.viewmodel

import com.example.tasklink.data.repository.AdminAccount
import com.example.tasklink.data.repository.AdminSectionOption
import com.example.tasklink.data.repository.AdminStudentEnrollmentsRepository
import com.example.tasklink.util.AppRole
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdminStudentEnrollmentsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `matricula en la seccion asignada y la conserva para el siguiente estudiante`() = runTest {
        val repository = EnrollmentRepository()
        val model = AdminStudentEnrollmentsViewModel(repository, initialSectionId = 44L)
        runCurrent()

        assertEquals(44L, model.uiState.value.sectionId)
        model.selectStudent("estudiante-prueba")
        model.saveEnrollment()
        runCurrent()

        assertEquals("estudiante-prueba" to 44L, repository.saved)
        assertEquals(44L, model.uiState.value.sectionId)
        assertNull(model.uiState.value.studentUid)
        assertFalse(model.uiState.value.canSave)
    }

    @Test
    fun `pide seleccionar seccion si la que llego desde asignaciones ya no existe`() = runTest {
        val model = AdminStudentEnrollmentsViewModel(EnrollmentRepository(), initialSectionId = 99L)
        runCurrent()

        model.selectStudent("estudiante-prueba")
        assertNull(model.uiState.value.sectionId)
        assertFalse(model.uiState.value.canSave)
    }

    private class EnrollmentRepository : AdminStudentEnrollmentsRepository {
        var saved: Pair<String, Long>? = null

        override suspend fun loadActiveStudents() =
            listOf(AdminAccount("estudiante-prueba", AppRole.ESTUDIANTE, active = true))

        override suspend fun loadSections() =
            listOf(AdminSectionOption(44L, 2026, "4", "B"))

        override suspend fun createEnrollment(studentUid: String, sectionId: Long): Long {
            saved = studentUid to sectionId
            return 1L
        }
    }
}
