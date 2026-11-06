package com.example.tasklink.data.repository

import androidx.room.withTransaction
import com.example.tasklink.data.local.room.CourseEntity
import com.example.tasklink.data.local.room.SectionEntity
import com.example.tasklink.data.local.room.TaskLinkDatabase
import com.example.tasklink.data.model.Course
import com.example.tasklink.data.model.SchoolSection
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocalAcademicCatalogRepository(
    private val database: TaskLinkDatabase
) : AcademicCatalogRepository {

    override fun observeCourses(): Flow<List<Course>> {
        return database.academicCatalogDao()
            .observeCourses()
            .map { entities ->
                entities.map {
                    Course(
                        id = it.id,
                        name = it.name
                    )
                }
            }
    }

    override fun observeSections(): Flow<List<SchoolSection>> {
        return database.academicCatalogDao()
            .observeSections()
            .map { entities ->
                entities.map {
                    SchoolSection(
                        id = it.id,
                        name = it.name,
                        grade = it.grade
                    )
                }
            }
    }

    override suspend fun addCourse(name: String) {
        val cleanName = name.trim()

        require(cleanName.isNotBlank()) {
            "Ingresa el nombre del curso."
        }

        require(cleanName.length <= 100) {
            "El curso solo permite máximo 100 caracteres."
        }

        database.withTransaction {
            val existing = database.academicCatalogDao()
                .getCourses()

            require(
                existing.none {
                    it.name.trim().equals(
                        cleanName,
                        ignoreCase = true
                    )
                }
            ) {
                "El curso ya está registrado."
            }

            database.academicCatalogDao().insertCourse(
                CourseEntity(
                    id = UUID.randomUUID().toString(),
                    name = cleanName
                )
            )
        }
    }

    override suspend fun addSection(
        name: String,
        grade: String
    ) {
        val cleanName = name.trim()
        val cleanGrade = grade.trim()

        require(cleanName.isNotBlank()) {
            "Ingresa el nombre de la sección"
        }

        require(cleanGrade.isNotBlank()) {
            "Ingresa el grado."
        }

        require(
            cleanName.length <= 100 &&
                    cleanGrade.length <= 100
        ) {
            "El grado y la sección permiten máximo 100 caracteres cada uno."
        }

        database.withTransaction {
            val existing = database.academicCatalogDao()
                .getSections()

            require(
                existing.none {
                    it.name.trim().equals(
                        cleanName,
                        ignoreCase = true
                    ) &&
                            it.grade.trim().equals(
                                cleanGrade,
                                ignoreCase = true
                            )
                }
            ) {
                "La sección ya está registrada para ese grado."
            }

            database.academicCatalogDao().insertSection(
                SectionEntity(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    grade = cleanGrade
                )
            )
        }
    }
}