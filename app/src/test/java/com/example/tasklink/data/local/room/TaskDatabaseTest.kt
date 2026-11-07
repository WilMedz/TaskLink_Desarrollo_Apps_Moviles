package com.example.tasklink.data.local.room

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import com.example.tasklink.data.model.ScheduleBlock
import com.example.tasklink.data.repository.LocalScheduleRepository
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.fail
import com.example.tasklink.data.repository.LocalAcademicCatalogRepository
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory


@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [28],
    application = Application::class
)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class TaskDatabaseTest {

    private lateinit var context: Context
    private lateinit var database: TaskLinkDatabase
    private lateinit var databaseName: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseName = "tasklink-test-${UUID.randomUUID()}.db"
        database = openDatabase()
    }

    private fun openDatabase(): TaskLinkDatabase {
        return Room.databaseBuilder(
            context,
            TaskLinkDatabase::class.java,
            databaseName
        )
            .addMigrations(
                DatabaseMigrations.MIGRATION_1_2,
                DatabaseMigrations.MIGRATION_2_3
            )
            .build()
    }

    private suspend fun prepareScheduleCatalog() {
        database.academicCatalogDao().insertCourse(
            CourseEntity(
                id = "course-1",
                name = "Matemática"
            )
        )

        database.academicCatalogDao().insertSection(
            SectionEntity(
                id = "section-1",
                name = "A",
                grade = "Primero de secundaria"
            )
        )
    }

    private fun scheduleBlock(
        id: String,
        start: String,
        end: String
    ) = ScheduleBlock(
        id = id,
        courseId = "course-1",
        sectionId = "section-1",
        day = DayOfWeek.MONDAY,
        startTime = LocalTime.parse(start),
        endTime = LocalTime.parse(end)
    )

    @After
    fun tearDown() {
        if (::database.isInitialized) {
            database.close()
        }

        if (::context.isInitialized && ::databaseName.isInitialized) {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun insertTask_canReadSameFields() = runBlocking {
        val task = TaskEntity(
            id = "task-1",
            title = "Resolver ejercicios",
            dueDate = "2027-12-15"
        )

        database.taskDao().insert(task)

        val savedTasks = database.taskDao()
            .observeTasks()
            .first()

        assertEquals(listOf(task), savedTasks)
    }

    @Test
    fun tasks_areOrderedByDateThenTitle() = runBlocking {
        val laterTask = TaskEntity(
            id = "task-1",
            title = "Actividad posterior",
            dueDate = "2027-12-20"
        )

        val firstTask = TaskEntity(
            id = "task-2",
            title = "Actividad 01",
            dueDate = "2027-12-15"
        )

        val secondTask = TaskEntity(
            id = "task-3",
            title = "Actividad 02",
            dueDate = "2027-12-15"
        )

        database.taskDao().insert(laterTask)
        database.taskDao().insert(secondTask)
        database.taskDao().insert(firstTask)

        val savedTasks = database.taskDao()
            .observeTasks()
            .first()

        assertEquals(
            listOf("task-2", "task-3", "task-1"),
            savedTasks.map { it.id }
        )
    }

    @Test
    fun closeAndReopenDatabase_preservesTask() = runBlocking {
        val task = TaskEntity(
            id = "task-persistent",
            title = "Leer un capítulo",
            dueDate = "2026-12-15"
        )

        database.taskDao().insert(task)

        database.close()

        database = openDatabase()

        val recoveredTasks = database.taskDao()
            .observeTasks()
            .first()

        assertEquals(1, recoveredTasks.size)
        assertEquals(task, recoveredTasks.single())
        assertTrue(database.isOpen)
    }

    @Test
    fun updateTask_changesFieldsWithoutCreatingAnotherRow() = runBlocking {
        val original = TaskEntity(
            id = "task-edit",
            title = "Título original",
            dueDate = "2026-12-15"
        )

        database.taskDao().insert(original)

        val edited = original.copy(
            title = "Título corregido",
            dueDate = "2026-12-20"
        )

        val affectedRows = database.taskDao().update(edited)

        val savedTasks = database.taskDao()
            .observeTasks()
            .first()

        assertEquals(1, affectedRows)
        assertEquals(listOf(edited), savedTasks)
    }

    @Test
    fun deleteTask_removesOnlySelectedTask() = runBlocking {
        val first = TaskEntity(
            id = "task-delete",
            title = "Eliminar  tarea",
            dueDate = "2026-12-15"
        )

        val second = TaskEntity(
            id = "task-keep",
            title = "Conservar  tarea",
            dueDate = "2026-12-20"
        )

        database.taskDao().insert(first)
        database.taskDao().insert(second)

        val affectedRows = database.taskDao()
            .deleteById(first.id)

        val savedTasks = database.taskDao()
            .observeTasks()
            .first()

        assertEquals(1, affectedRows)
        assertEquals(listOf(second), savedTasks)
    }

    @Test
    fun missingTask_updateAndDeleteAffectZeroRows() = runBlocking {
        val missingTask = TaskEntity(
            id = "missing",
            title = "Tarea inexistente",
            dueDate = "2026-12-15"
        )

        assertEquals(
            0,
            database.taskDao().update(missingTask)
        )

        assertEquals(
            0,
            database.taskDao().deleteById(missingTask.id)
        )

        assertTrue(
            database.taskDao().observeTasks().first().isEmpty()
        )
    }

    @Test
    fun schedule_canBeSavedWithExistingCourseAndSection() = runBlocking {
        database.academicCatalogDao().insertCourse(
            CourseEntity(
                id = "course-1",
                name = "Matemática"
            )
        )

        database.academicCatalogDao().insertSection(
            SectionEntity(
                id = "section-1",
                name = "A",
                grade = "Primero de secundaria"
            )
        )

        val block = ScheduleEntity(
            id = "block-1",
            courseId = "course-1",
            sectionId = "section-1",
            dayOfWeek = 1,
            startTime = "08:00",
            endTime = "09:00"
        )

        database.scheduleDao().insert(block)

        val savedBlocks = database.scheduleDao()
            .observeBlocks()
            .first()

        assertEquals(listOf(block), savedBlocks)
    }

    @Test
    fun migrationFromVersion1_preservesExistingTask() = runBlocking {
        database.close()
        context.deleteDatabase(databaseName)

        // Prepara el esquema de tareas de la versión 1.
        val oldDatabase = context.openOrCreateDatabase(
            databaseName,
            Context.MODE_PRIVATE,
            null
        )

        try {
            oldDatabase.execSQL(
                """
            CREATE TABLE `tasks` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `dueDate` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
            )

            oldDatabase.execSQL(
                """
            INSERT INTO tasks (id, title, dueDate)
            VALUES ('old-task', 'Tarea anterior', '2027-12-15')
            """.trimIndent()
            )

            oldDatabase.version = 1
        } finally {
            oldDatabase.close()
        }

        // Room abre la versión anterior y hace la migración.
        database = openDatabase()

        val recoveredTasks = database.taskDao()
            .observeTasks()
            .first()

        assertEquals(
            listOf(
                TaskEntity(
                    id = "old-task",
                    title = "Tarea anterior",
                    dueDate = "2027-12-15"
                )
            ),
            recoveredTasks
        )

        assertTrue(
            database.academicCatalogDao()
                .observeCourses()
                .first()
                .isEmpty()
        )

        assertTrue(
            database.scheduleDao()
                .observeBlocks()
                .first()
                .isEmpty()
        )
    }

    @Test
    fun scheduleRepository_savesAndReadsDomainModel() = runBlocking {
        prepareScheduleCatalog()

        val repository = LocalScheduleRepository(database)
        val block = scheduleBlock(
            id = "block-1",
            start = "08:00",
            end = "09:00"
        )

        repository.addBlock(block)

        assertEquals(
            listOf(block),
            repository.observeBlocks().first()
        )
    }

    @Test
    fun scheduleRepository_rejectsOverlapWithoutChangingData() = runBlocking {
        prepareScheduleCatalog()

        val repository = LocalScheduleRepository(database)

        val original = scheduleBlock(
            id = "original",
            start = "08:00",
            end = "10:00"
        )

        repository.addBlock(original)

        val overlapping = scheduleBlock(
            id = "overlapping",
            start = "09:00",
            end = "11:00"
        )

        try {
            repository.addBlock(overlapping)
            fail("Se debe rechazar el horario superpuesto.")
        } catch (exception: IllegalArgumentException) {
            assertTrue(
                exception.message.orEmpty().contains(
                    "La sección ya tiene una clase en ese horario."
                )
            )
        }

        assertEquals(
            listOf(original),
            repository.observeBlocks().first()
        )
    }

    @Test
    fun scheduleRepository_allowsConsecutiveClasses() = runBlocking {
        prepareScheduleCatalog()

        val repository = LocalScheduleRepository(database)

        val first = scheduleBlock(
            id = "first",
            start = "08:00",
            end = "09:00"
        )

        val second = scheduleBlock(
            id = "second",
            start = "09:00",
            end = "10:00"
        )

        repository.addBlock(first)
        repository.addBlock(second)

        assertEquals(
            listOf(first, second),
            repository.observeBlocks().first()
        )
    }

    @Test
    fun scheduleRepository_rejectsInvalidRange() = runBlocking {
        prepareScheduleCatalog()

        val repository = LocalScheduleRepository(database)

        val invalid = scheduleBlock(
            id = "invalid",
            start = "10:00",
            end = "09:00"
        )

        try {
            repository.addBlock(invalid)
            fail("Se debe rechazar el rango de horas.")
        } catch (exception: IllegalArgumentException) {
            assertTrue(
                exception.message.orEmpty().contains(
                    "La hora final debe ser posterior a la inicial."
                )
            )
        }

        assertTrue(
            repository.observeBlocks().first().isEmpty()
        )
    }

    @Test
    fun catalogRepository_savesTrimmedCourseName() = runBlocking {
        val repository = LocalAcademicCatalogRepository(database)

        repository.addCourse("  Matemática  ")

        val courses = repository.observeCourses().first()

        assertEquals(1, courses.size)
        assertEquals("Matemática", courses.single().name)
        assertTrue(courses.single().id.isNotBlank())
    }

    @Test
    fun catalogRepository_rejectsBlankCourse() = runBlocking {
        val repository = LocalAcademicCatalogRepository(database)

        try {
            repository.addCourse("   ")
            fail("Se rechaza el nombre vacío.")
        } catch (exception: IllegalArgumentException) {
            assertEquals(
                "Ingresa el nombre del curso.",
                exception.message
            )
        }

        assertTrue(repository.observeCourses().first().isEmpty())
    }

    @Test
    fun catalogRepository_rejectsDuplicateCourse() = runBlocking {
        val repository = LocalAcademicCatalogRepository(database)

        repository.addCourse("Matemática")

        try {
            repository.addCourse("  matemática  ")
            fail("Se rechaza el curso duplicado.")
        } catch (exception: IllegalArgumentException) {
            assertEquals(
                "El curso ya está registrado.",
                exception.message
            )
        }

        assertEquals(
            1,
            repository.observeCourses().first().size
        )
    }

    @Test
    fun catalogRepository_rejectsSectionWithoutGrade() = runBlocking {
        val repository = LocalAcademicCatalogRepository(database)

        try {
            repository.addSection(
                name = "A",
                grade = " "
            )

            fail("Se rechaza la sección sin grado.")
        } catch (exception: IllegalArgumentException) {
            assertEquals(
                "Ingresa el grado.",
                exception.message
            )
        }

        assertTrue(repository.observeSections().first().isEmpty())
    }

    @Test
    fun catalogRepository_checksSectionDuplicatesWithinGrade() = runBlocking {
        val repository = LocalAcademicCatalogRepository(database)

        repository.addSection(
            name = "A",
            grade = "Primero de secundaria"
        )

        // misma sección en otro grado está permitida.
        repository.addSection(
            name = "A",
            grade = "Segundo de secundaria"
        )

        try {
            repository.addSection(
                name = " a ",
                grade = " primero de secundaria "
            )

            fail("Se rechaza la sección duplicada.")
        } catch (exception: IllegalArgumentException) {
            assertEquals(
                "La sección ya está registrada para ese grado.",
                exception.message
            )
        }

        val sections = repository.observeSections().first()

        assertEquals(2, sections.size)
        assertTrue(
            sections.any {
                it.name == "A" &&
                        it.grade == "Primero de secundaria"
            }
        )
        assertTrue(
            sections.any {
                it.name == "A" &&
                        it.grade == "Segundo de secundaria"
            }
        )
    }

    @Test
    fun task_canReferenceExistingCourseAndSection() = runBlocking {
        prepareScheduleCatalog()

        val task = TaskEntity(
            id = "linked-task",
            title = "Resolver ejercicios",
            dueDate = "2027-12-15",
            courseId = "course-1",
            sectionId = "section-1"
        )

        database.taskDao().insert(task)

        assertEquals(
            listOf(task),
            database.taskDao().observeTasks().first()
        )
    }

    @Test
    fun migrationFromVersion2_preservesUnassignedTask() = runBlocking {
        database.close()
        context.deleteDatabase(databaseName)

        val configuration = SupportSQLiteOpenHelper.Configuration
            .builder(context)
            .name(databaseName)
            .callback(
                object : SupportSQLiteOpenHelper.Callback(2) {

                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                        CREATE TABLE `tasks` (
                            `id` TEXT NOT NULL,
                            `title` TEXT NOT NULL,
                            `dueDate` TEXT NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                        )

                        // Completa el esquema que tenía la versión 2.
                        DatabaseMigrations.MIGRATION_1_2.migrate(db)
                    }

                    override fun onUpgrade(
                        db: SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int
                    ) {
                        error("Esta preparación solo crea la versión 2.")
                    }
                }
            )
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory()
            .create(configuration)

        try {
            helper.writableDatabase.execSQL(
                """
            INSERT INTO tasks (id, title, dueDate)
            VALUES ('legacy-task', 'Tarea conservada', '2027-12-15')
            """.trimIndent()
            )
        } finally {
            helper.close()
        }

        database = openDatabase()

        val recovered = database.taskDao()
            .observeTasks()
            .first()

        assertEquals(
            listOf(
                TaskEntity(
                    id = "legacy-task",
                    title = "Tarea conservada",
                    dueDate = "2027-12-15",
                    courseId = null,
                    sectionId = null
                )
            ),
            recovered
        )
    }

}