package com.tasklink.backend.academic;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/teaching-assignments")
@PreAuthorize("@accountAuthorization.isAdmin(authentication)")
public class TeachingAssignmentController {

    private final TeachingAssignmentService service;

    public TeachingAssignmentController(TeachingAssignmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<AssignmentSummary> list() {
        return service.listForAdmin().stream()
                .map(assignment -> new AssignmentSummary(
                        assignment.getId(),
                        assignment.getCourse().getId(),
                        assignment.getCourse().getName(),
                        assignment.getSection().getId(),
                        assignment.getSection().getGrade(),
                        assignment.getSection().getName(),
                        assignment.getSection().getSchoolYear(),
                        assignment.getSection().getPeriod(),
                        assignment.getTeacher().getUid(),
                        assignment.getTeacher().getDisplayName()
                ))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentResponse create(@RequestBody CreateAssignmentRequest request) {
        TeachingAssignment assignment = service.create(
                request.teacherUid(), request.courseId(), request.sectionId()
        );

        return new AssignmentResponse(
                assignment.getId(),
                assignment.getTeacher().getUid(),
                assignment.getCourse().getId(),
                assignment.getSection().getId()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail assignmentConflict() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "No se pudo guardar la asignación. Comprueba si el docente ya está asignado a ese curso y sección."
        );
    }

    public record CreateAssignmentRequest(String teacherUid, Long courseId, Long sectionId) {}

    public record AssignmentResponse(Long id, String teacherUid, Long courseId, Long sectionId) {}

    public record AssignmentSummary(
            Long assignmentId,
            Long courseId,
            String courseName,
            Long sectionId,
            String grade,
            String sectionName,
            int schoolYear,
            String period,
            String teacherUid,
            String teacherName
    ) {}
}