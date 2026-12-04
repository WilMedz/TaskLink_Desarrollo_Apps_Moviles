package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.api.ApiPage;
import com.tasklink.backend.security.AcademicAccess;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentGradesController {

    private final AcademicAccess access;
    private final TaskSubmissionRepository submissions;

    public StudentGradesController(AcademicAccess access, TaskSubmissionRepository submissions) {
        this.access = access;
        this.submissions = submissions;
    }

    @GetMapping("/api/student/grades")
    public ApiPage<GradeEntry> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size
    ) {
        access.requireRole(jwt, AccountRole.ESTUDIANTE);
        return ApiPage.from(submissions.gradesForStudent(jwt.getSubject(), ApiPage.request(page, size))
                .map(row -> new GradeEntry(
                        row.getSubmissionId(), row.getTaskId(), row.getTitle(), row.getCourseName(),
                        row.getPeriod(), row.getGrade(), row.getFeedback()
                )));
    }

    public record GradeEntry(long submissionId, long taskId, String title, String courseName, String period,
                             int grade, String feedback) {}
}
