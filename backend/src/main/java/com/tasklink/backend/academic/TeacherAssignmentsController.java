package com.tasklink.backend.academic;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TeacherAssignmentsController {

    private final TeachingAssignmentService service;
    private final StudentEnrollmentService students;

    public TeacherAssignmentsController(
            TeachingAssignmentService service,
            StudentEnrollmentService students
    ) {
        this.service = service;
        this.students = students;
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

    @GetMapping("/api/teacher/teaching-assignments/{assignmentId}/students")
    public List<StudentResponse> listStudents(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable long assignmentId
    ) {
        return students.listForTeacherAssignment(jwt, assignmentId).stream()
                .map(enrollment -> new StudentResponse(
                        enrollment.getStudent().getUid(),
                        enrollment.getStudent().getDisplayName(),
                        enrollment.getStudent().getEmail()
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

    public record StudentResponse(String studentUid, String displayName, String email) {}
}
