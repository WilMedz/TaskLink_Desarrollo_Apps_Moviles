package com.tasklink.backend.academic;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin/courses")
@PreAuthorize("@accountAuthorization.isAdmin(authentication)")
public class CourseController {

    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    @GetMapping
    public List<CourseResponse> list() {
        return service.list().stream()
                .map(CourseResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse create(@RequestBody CreateCourseRequest request) {
        return CourseResponse.from(service.create(request.name()));
    }

    @PutMapping("/{courseId}")
    public CourseResponse update(@PathVariable long courseId, @RequestBody UpdateCourseRequest request) {
        return CourseResponse.from(service.update(courseId, request.name()));
    }

    @DeleteMapping("/{courseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long courseId) {
        service.delete(courseId);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalidName(IllegalArgumentException error) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, error.getMessage()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail courseConflict() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Ya existe un curso con ese nombre."
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail courseUnavailable(ResponseStatusException error) {
        return ProblemDetail.forStatusAndDetail(
                error.getStatusCode(),
                error.getReason() == null ? "La operación sobre el curso no se pudo completar." : error.getReason()
        );
    }

    public record CreateCourseRequest(String name) {}
    public record UpdateCourseRequest(String name) {}

    public record CourseResponse(Long id, String name) {
        private static CourseResponse from(Course course) {
            return new CourseResponse(course.getId(), course.getName());
        }
    }
}