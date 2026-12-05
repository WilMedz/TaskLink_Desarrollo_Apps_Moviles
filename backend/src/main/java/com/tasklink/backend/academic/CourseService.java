package com.tasklink.backend.academic;

import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courses;
    private final TeachingAssignmentRepository assignments;

    public CourseService(CourseRepository courses, TeachingAssignmentRepository assignments) {
        this.courses = courses;
        this.assignments = assignments;
    }

    @Transactional
    public Course create(String name) {
        return courses.saveAndFlush(new Course(name));
    }

    @Transactional(readOnly = true)
    public List<Course> list() {
        return courses.findAll(Sort.by("nameKey"));
    }

    @Transactional
    public Course update(long courseId, String name) {
        Course course = courses.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El curso no existe."));
        course.setName(name);
        return courses.saveAndFlush(course);
    }

    @Transactional
    public void delete(long courseId) {
        Course course = courses.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El curso no existe."));
        if (assignments.existsByCourse_Id(courseId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el curso porque está vinculado a una asignación docente."
            );
        }
        try {
            courses.delete(course);
            courses.flush();
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el curso porque tiene información académica vinculada.",
                    error
            );
        }
    }
}