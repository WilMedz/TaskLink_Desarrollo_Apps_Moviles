
package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.security.AcademicAccess;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentAssignmentsController {

    private final TeachingAssignmentRepository assignments;
    private final AcademicAccess access;

    public StudentAssignmentsController(
            TeachingAssignmentRepository assignments,
            AcademicAccess access
    ) {
        this.assignments = assignments;
        this.access = access;
    }

    @GetMapping("/api/student/assignments")
    @Transactional(readOnly = true)
    public List<AssignmentResponse> list(
            @AuthenticationPrincipal Jwt jwt
    ) {

        var student = access.requireRole(
                jwt,
                AccountRole.ESTUDIANTE
        );

        return assignments
                .findForStudent(student.getUid())
                .stream()
                .map(assignment -> {

                    var course = assignment.getCourse();
                    var section = assignment.getSection();

                    return new AssignmentResponse(
                            assignment.getId(),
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
