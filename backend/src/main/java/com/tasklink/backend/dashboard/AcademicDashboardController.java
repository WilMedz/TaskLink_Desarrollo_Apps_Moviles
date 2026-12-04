package com.tasklink.backend.dashboard;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AcademicDashboardController {

    private final AcademicDashboardService dashboards;

    public AcademicDashboardController(AcademicDashboardService dashboards) {
        this.dashboards = dashboards;
    }

    @GetMapping("/api/tutor/students/{studentUid}/dashboard")
    public AcademicDashboardService.GuardianDashboard forGuardian(
            @AuthenticationPrincipal Jwt jwt, @PathVariable String studentUid
    ) {
        return dashboards.forGuardian(jwt, studentUid);
    }

    @GetMapping("/api/admin/dashboard")
    public AcademicDashboardService.AdminDashboard forAdmin(@AuthenticationPrincipal Jwt jwt) {
        return dashboards.forAdmin(jwt);
    }

    @GetMapping("/api/teacher/teaching-assignments/{assignmentId}/dashboard")
    public AcademicDashboardService.TeacherDashboard forTeacher(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId
    ) {
        return dashboards.forTeacher(jwt, assignmentId);
    }
}
