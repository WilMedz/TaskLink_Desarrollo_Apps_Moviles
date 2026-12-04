
package com.tasklink.backend.academic;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/teaching-assignments")
@PreAuthorize("@accountAuthorization.isAdmin(authentication)")
public class TeachingAssignmentController {

    private final TeachingAssignmentService service;

    public TeachingAssignmentController(
            TeachingAssignmentService service
    ) {
        this.service = service;
    }

    @GetMapping
    public List<AssignmentDetailResponse> list() {

        return service.listForAdmin()
                .stream()
                .map(assignment -> {

                    var teacher = assignment.getTeacher();
                    var course = assignment.getCourse();
                    var section = assignment.getSection();

                    return new AssignmentDetailResponse(
                            assignment.getId(),
                            teacher.getUid(),
                            teacher.getDisplayName(),
                            course.getId(),
                            course.getName(),
                            section.getId(),
                            section.getGrade(),
                            section.getName(),
                            section.getSchoolYear(),
                            section.getPeriod()
                    );
                })
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentResponse create(
            @RequestBody CreateAssignmentRequest request
    ) {

        TeachingAssignment assignment = service.create(
                request.teacherUid(),
                request.courseId(),
                request.sectionId()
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
                "No se pudo guardar la asignación. "
                        + "Comprueba si el docente ya está "
                        + "asignado a ese curso y sección."
        );
    }

    public record CreateAssignmentRequest(
            String teacherUid,
            Long courseId,
            Long sectionId
    ) {}

    public record AssignmentResponse(
            Long id,
            String teacherUid,
            Long courseId,
            Long sectionId
    ) {}

    public record AssignmentDetailResponse(
            Long assignmentId,
            String teacherUid,
            String teacherName,
            Long courseId,
            String courseName,
            Long sectionId,
            String grade,
            String sectionName,
            int schoolYear,
            String period
    ) {}
}
