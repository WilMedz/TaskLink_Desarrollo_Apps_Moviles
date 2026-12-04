package com.tasklink.backend.academic;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentTasksController {

    private final AcademicTaskService tasks;

    public StudentTasksController(AcademicTaskService tasks) {
        this.tasks = tasks;
    }

    @GetMapping("/api/student/tasks")
    public List<AcademicTaskService.StudentTask> list(@AuthenticationPrincipal Jwt jwt) {
        return tasks.listForStudent(jwt);
    }
}