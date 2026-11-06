package com.example.tasklink.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasklink.data.model.Course
import com.example.tasklink.data.model.ScheduleBlock
import com.example.tasklink.data.model.SchoolSection
import com.example.tasklink.data.repository.AcademicCatalogRepository
import com.example.tasklink.data.repository.ScheduleRepository
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScheduleUiState(
    val courses: List<Course> = emptyList(),
    val sections: List<SchoolSection> = emptyList(),
    val blocks: List<ScheduleBlock> = emptyList(),
    val courseName: String = "",
    val sectionName: String = "",
    val grade: String = "",
    val selectedCourseId: String? = null,
    val selectedSectionId: String? = null,
    val selectedDay: DayOfWeek = DayOfWeek.MONDAY,
    val startTime: String = "",
    val endTime: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val message: String? = null
)

class ScheduleViewModel(
    private val catalogRepository: AcademicCatalogRepository,
    private val scheduleRepository: ScheduleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState = _uiState.asStateFlow()

    private val timeFormatter = DateTimeFormatter
        .ofPattern("HH:mm")
        .withResolverStyle(ResolverStyle.STRICT)

    init {
        viewModelScope.launch {
            combine(
                catalogRepository.observeCourses(),
                catalogRepository.observeSections(),
                scheduleRepository.observeBlocks()
            ) { courses, sections, blocks ->
                Triple(courses, sections, blocks)
            }
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            message = "No se pudieron cargar los horarios y el catálogo."
                        )
                    }
                }
                .collect { (courses, sections, blocks) ->
                    _uiState.update { state ->
                        state.copy(
                            courses = courses,
                            sections = sections,
                            blocks = blocks,
                            isLoading = false
                        )
                    }
                }
        }
    }

    private fun updateForm(
        transform: (ScheduleUiState) -> ScheduleUiState
    ) {
        _uiState.update {
            if (it.isSaving) it else transform(it)
        }
    }

    fun onCourseNameChanged(value: String) {
        updateForm {
            it.copy(courseName = value, message = null)
        }
    }

    fun onSectionNameChanged(value: String) {
        updateForm {
            it.copy(sectionName = value, message = null)
        }
    }

    fun onGradeChanged(value: String) {
        updateForm {
            it.copy(grade = value, message = null)
        }
    }

    fun onCourseSelected(id: String) {
        updateForm { state ->
            if (state.courses.any { it.id == id }) {
                state.copy(
                    selectedCourseId = id,
                    message = null
                )
            } else {
                state
            }
        }
    }

    fun onSectionSelected(id: String) {
        updateForm { state ->
            if (state.sections.any { it.id == id }) {
                state.copy(
                    selectedSectionId = id,
                    message = null
                )
            } else {
                state
            }
        }
    }

    fun onDaySelected(day: DayOfWeek) {
        updateForm {
            it.copy(selectedDay = day, message = null)
        }
    }

    fun onStartTimeChanged(value: String) {
        updateForm {
            it.copy(startTime = value, message = null)
        }
    }

    fun onEndTimeChanged(value: String) {
        updateForm {
            it.copy(endTime = value, message = null)
        }
    }

    fun dismissMessage() {
        _uiState.update {
            it.copy(message = null)
        }
    }

    fun addCourse() {
        val name = _uiState.value.courseName

        performSave(
            action = {
                catalogRepository.addCourse(name)
            },
            onSuccess = {
                it.copy(
                    courseName = "",
                    message = "Curso registrado."
                )
            }
        )
    }

    fun addSection() {
        val current = _uiState.value

        performSave(
            action = {
                catalogRepository.addSection(
                    name = current.sectionName,
                    grade = current.grade
                )
            },
            onSuccess = {
                it.copy(
                    sectionName = "",
                    grade = "",
                    message = "Sección registrada."
                )
            }
        )
    }

    fun addBlock() {
        val current = _uiState.value

        if (current.isLoading || current.isSaving) return

        val courseId = current.selectedCourseId
        val sectionId = current.selectedSectionId

        if (
            courseId == null ||
            current.courses.none { it.id == courseId }
        ) {
            _uiState.update {
                it.copy(message = "Selecciona un curso registrado.")
            }
            return
        }

        if (
            sectionId == null ||
            current.sections.none { it.id == sectionId }
        ) {
            _uiState.update {
                it.copy(message = "Selecciona una sección registrada.")
            }
            return
        }

        val start = parseTime(current.startTime)
        val end = parseTime(current.endTime)

        if (start == null || end == null) {
            _uiState.update {
                it.copy(
                    message = "Ingresa horas válidas en formato HH:mm, por ejemplo 08:00."
                )
            }
            return
        }

        val block = ScheduleBlock(
            id = UUID.randomUUID().toString(),
            courseId = courseId,
            sectionId = sectionId,
            day = current.selectedDay,
            startTime = start,
            endTime = end
        )

        performSave(
            action = {
                scheduleRepository.addBlock(block)
            },
            onSuccess = {
                it.copy(
                    startTime = "",
                    endTime = "",
                    message = "Horario registrado."
                )
            }
        )
    }

    private fun parseTime(value: String): LocalTime? {
        val cleanValue = value.trim()

        if (!Regex("[0-9]{2}:[0-9]{2}").matches(cleanValue)) {
            return null
        }

        return try {
            LocalTime.parse(cleanValue, timeFormatter)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private fun performSave(
        action: suspend () -> Unit,
        onSuccess: (ScheduleUiState) -> ScheduleUiState
    ) {
        val current = _uiState.value

        if (current.isLoading || current.isSaving) return

        _uiState.update {
            it.copy(
                isSaving = true,
                message = null
            )
        }

        viewModelScope.launch {
            try {
                action()

                _uiState.update {
                    onSuccess(it).copy(isSaving = false)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: IllegalArgumentException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = exception.message
                            ?: "Revisa los datos ingresados."
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = "No se pudo guardar. Inténtalo nuevamente."
                    )
                }
            }
        }
    }

    companion object {

        fun factory(
            catalogRepository: AcademicCatalogRepository,
            scheduleRepository: ScheduleRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ScheduleViewModel(
                    catalogRepository = catalogRepository,
                    scheduleRepository = scheduleRepository
                )
            }
        }
    }
}