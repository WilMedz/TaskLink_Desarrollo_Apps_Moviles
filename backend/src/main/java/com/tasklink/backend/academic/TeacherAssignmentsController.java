package com.tasklink.backend.academic;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TeacherAssignmentsController {

    private final TeachingAssignmentService service;

    public TeacherAssignmentsController(TeachingAssignmentService service) {
        this.service = service;
    }

    @GetMapping("/api/teacher/assignments")
    public List<AssignmentResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.listForTeacher(jwt).stream()
                .map(assignment -> new AssignmentResponse(
                        assignment.getId(),
                        assignment.getCourse().getId(),
                        assignment.getCourse().getName(),
                        assignment.getSection().getId(),
                        assignment.getSection().getGrade(),
                        assignment.getSection().getName(),
                        assignment.getSection().getSchoolYear(),
                        assignment.getSection().getPeriod()
                ))
                .toList();
    }

    public record AssignmentResponse(
            Long assignmentId,
            Long courseId,
            String courseName,
            Long sectionId,
            String grade,
            String sectionName,
            int schoolYear,
            String period
    ) {}
}
