package com.example.tasklink.data.repository

import com.example.tasklink.data.remote.AdminTeachingAssignmentsApi
import com.example.tasklink.data.remote.CreateTeachingAssignmentRequest
import com.example.tasklink.util.AppRole
import retrofit2.Response
import com.example.tasklink.data.remote.CreateAdminCourseRequest
import com.example.tasklink.data.remote.CreateAdminSectionRequest

data class AdminCourseOption(
    val id: Long,
    val name: String
)

data class AdminSectionOption(
    val id: Long,
    val schoolYear: Int,
    val grade: String,
    val name: String
)
interface AdminTeachingAssignmentsRepository {
    suspend fun createAssignment(
        teacherUid: String,
        courseId: Long,
        sectionId: Long
    ): Long

    suspend fun loadActiveTeachers(): List<AdminAccount>
    suspend fun loadCourses(): List<AdminCourseOption>
    suspend fun loadSections(): List<AdminSectionOption>
    suspend fun createCourse(name: String): Long
    suspend fun createSection(schoolYear: Int, grade: String, name: String): Long
}

class AdminTeachingAssignmentException(message: String) : Exception(message)

class RetrofitAdminTeachingAssignmentsRepository(
    private val api: AdminTeachingAssignmentsApi,
    private val accountsRepository: AdminAccountsRepository
) : AdminTeachingAssignmentsRepository {

    override suspend fun createCourse(name: String): Long {
        val response = api.createCourse(CreateAdminCourseRequest(name.trim()))

        return createdCatalogId(
            status = response.code(),
            id = response.body()?.id,
            item = "el curso"
        )
    }

    override suspend fun createSection(
        schoolYear: Int,
        grade: String,
        name: String
    ): Long {
        val response = api.createSection(
            CreateAdminSectionRequest(
                schoolYear = schoolYear,
                grade = grade.trim(),
                name = name.trim()
            )
        )

        return createdCatalogId(
            status = response.code(),
            id = response.body()?.id,
            item = "la sección"
        )
    }

    private fun createdCatalogId(status: Int, id: Long?, item: String): Long {
        if (status != 201) {
            val message = when (status) {
                400 -> "Revisa los datos para registrar $item."
                401 -> "Tu sesión no pudo validarse. Vuelve a iniciar sesión."
                403 -> "Tu cuenta no tiene permiso para registrar $item."
                409 -> "Ya existe un registro con esos datos."
                else -> "No se pudo registrar $item."
            }
            throw AdminTeachingAssignmentException(message)
        }

        return id?.takeIf { it > 0 }
            ?: throw AdminTeachingAssignmentException(
                "El servidor confirmó el registro, pero no devolvió un ID válido."
            )
    }

    override suspend fun loadCourses(): List<AdminCourseOption> {
        return catalogBody(api.listCourses(), "cursos").map { item ->
            val course = item ?: invalidCatalog("cursos")
            val id = course.id?.takeIf { it > 0 } ?: invalidCatalog("cursos")
            val name = course.name?.takeIf { it.isNotBlank() }
                ?: invalidCatalog("cursos")

            AdminCourseOption(id = id, name = name)
        }
    }

    override suspend fun loadSections(): List<AdminSectionOption> {
        return catalogBody(api.listSections(), "secciones").map { item ->
            val section = item ?: invalidCatalog("secciones")
            val id = section.id?.takeIf { it > 0 } ?: invalidCatalog("secciones")
            val schoolYear = section.schoolYear?.takeIf { it > 0 }
                ?: invalidCatalog("secciones")
            val grade = section.grade?.takeIf { it.isNotBlank() }
                ?: invalidCatalog("secciones")
            val name = section.name?.takeIf { it.isNotBlank() }
                ?: invalidCatalog("secciones")

            AdminSectionOption(id = id, schoolYear = schoolYear, grade = grade, name = name)
        }
    }

    private fun <T> catalogBody(
        response: Response<List<T?>>,
        catalog: String
    ): List<T?> {
        if (!response.isSuccessful) {
            val message = when (response.code()) {
                401 -> "Tu sesión no pudo validarse. Vuelve a iniciar sesión."
                403 -> "Tu cuenta no tiene permiso para consultar $catalog."
                else -> "No se pudo cargar el catálogo de $catalog."
            }
            throw AdminTeachingAssignmentException(message)
        }

        return response.body() ?: invalidCatalog(catalog)
    }

    private fun invalidCatalog(catalog: String): Nothing {
        throw AdminTeachingAssignmentException(
            "El servidor devolvió datos no válidos para el catálogo de $catalog."
        )
    }

    override suspend fun loadActiveTeachers(): List<AdminAccount> {
        val teachers = mutableListOf<AdminAccount>()
        var page = 0

        while (true) {
            val result = accountsRepository.loadPage(page)
            teachers.addAll(
                result.accounts.filter { it.role == AppRole.DOCENTE && it.active }
            )

            if (page + 1 >= result.totalPages) {
                return teachers.distinctBy { it.uid }
            }

            page++
        }
    }

    override suspend fun createAssignment(
        teacherUid: String,
        courseId: Long,
        sectionId: Long
    ): Long {
        val response = api.createAssignment(
            CreateTeachingAssignmentRequest(
                teacherUid = teacherUid.trim(),
                courseId = courseId,
                sectionId = sectionId
            )
        )

        if (response.code() != 201) {
            val message = when (response.code()) {
                400 -> "Revisa el docente, el curso y la sección seleccionados."
                401 -> "Tu sesión no pudo validarse. Vuelve a iniciar sesión."
                403 -> "Tu cuenta no tiene permiso para crear asignaciones."
                404 -> "Alguno de los registros seleccionados ya no está disponible."
                409 -> "La asignación entra en conflicto con un registro existente."
                else -> "No se pudo crear la asignación."
            }

            throw AdminTeachingAssignmentException(message)
        }

        return response.body()?.id?.takeIf { it > 0 }
            ?: throw AdminTeachingAssignmentException(
                "El servidor confirmó la creación, pero no devolvió un ID válido."
            )
    }
}