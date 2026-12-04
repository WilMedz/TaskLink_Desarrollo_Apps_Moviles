package com.example.tasklink.data.repository

import com.example.tasklink.data.remote.AdminStudentEnrollmentsApi
import com.example.tasklink.data.remote.CreateStudentEnrollmentRequest
import com.example.tasklink.util.AppRole

interface AdminStudentEnrollmentsRepository {
    suspend fun loadActiveStudents(): List<AdminAccount>
    suspend fun loadSections(): List<AdminSectionOption>
    suspend fun createEnrollment(studentUid: String, sectionId: Long): Long
}

class AdminStudentEnrollmentException(message: String) : Exception(message)

class RetrofitAdminStudentEnrollmentsRepository(
    private val api: AdminStudentEnrollmentsApi,
    private val accountsRepository: AdminAccountsRepository,
    private val loadSectionOptions: suspend () -> List<AdminSectionOption>
) : AdminStudentEnrollmentsRepository {

    override suspend fun loadActiveStudents(): List<AdminAccount> {
        return accountsRepository.loadActiveAccountsByRole(AppRole.ESTUDIANTE)
    }

    override suspend fun loadSections(): List<AdminSectionOption> {
        return loadSectionOptions()
    }

    override suspend fun createEnrollment(studentUid: String, sectionId: Long): Long {
        val request = CreateStudentEnrollmentRequest(
            studentUid = studentUid.trim(),
            sectionId = sectionId
        )
        val response = api.createEnrollment(request)

        if (response.code() != 201) {
            val message = when (response.code()) {
                400 -> "Selecciona una cuenta de estudiante activa y una sección válida."
                401 -> "Tu sesión no pudo validarse. Vuelve a iniciar sesión."
                403 -> "Tu cuenta no tiene permiso para registrar matrículas."
                404 -> "El estudiante o la sección ya no están disponibles."
                409 -> "El estudiante ya está matriculado en esta sección."
                else -> "No se pudo registrar la matrícula."
            }
            throw AdminStudentEnrollmentException(message)
        }

        val body = response.body()
            ?: throw AdminStudentEnrollmentException(
                "El servidor no devolvió los datos de la matrícula."
            )

        val id = body.id
        if (id == null || id <= 0 ||
            body.studentUid != request.studentUid ||
            body.sectionId != request.sectionId
        ) {
            throw AdminStudentEnrollmentException(
                "La respuesta del servidor no coincide con la matrícula solicitada."
            )
        }

        return id
    }
}