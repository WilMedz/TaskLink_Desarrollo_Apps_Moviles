package com.tasklink.backend.academic;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentSectionsController {

    private final StudentEnrollmentService service;
    private final TeachingAssignmentService assignments;

    public StudentSectionsController(
            StudentEnrollmentService service,
            TeachingAssignmentService assignments
    ) {
        this.service = service;
        this.assignments = assignments;
    }

    @GetMapping("/api/student/sections")
    public List<SectionResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.listSectionsForStudent(jwt).stream()
                .map(section -> new SectionResponse(
                        section.getId(),
                        section.getSchoolYear(),
                        section.getGrade(),
                        section.getName(),
                        section.getPeriod()
                ))
                .toList();
    }

    @GetMapping("/api/student/assignments")
    public List<StudentAssignmentResponse> listAssignments(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return assignments.listForStudent(jwt).stream()
                .map(assignment -> new StudentAssignmentResponse(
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

    public record SectionResponse(Long id, int schoolYear, String grade, String name, String period) {}

    public record StudentAssignmentResponse(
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
