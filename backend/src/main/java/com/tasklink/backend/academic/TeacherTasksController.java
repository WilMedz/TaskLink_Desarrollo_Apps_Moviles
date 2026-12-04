package com.tasklink.backend.academic;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/tasks")
public class TeacherTasksController {

    private final AcademicTaskService tasks;

    public TeacherTasksController(AcademicTaskService tasks) {
        this.tasks = tasks;
    }

    @GetMapping
    public List<PublishedTask> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("assignmentId") Long assignmentId
    ) {
        return tasks.listForTeacher(jwt, assignmentId).stream()
                .map(task -> toResponse(task, assignmentId))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PublishedTask publish(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody PublishTaskRequest request
    ) {
        AcademicTask task = tasks.publish(
                jwt,
                request.assignmentId(),
                request.title(),
                request.description(),
                request.dueDate()
        );

        return toResponse(task, request.assignmentId());
    }

    private PublishedTask toResponse(AcademicTask task, Long assignmentId) {
        return new PublishedTask(
                task.getId(),
                assignmentId,
                task.getTitle(),
                task.getDescription(),
                task.getDueDate(),
                task.getStatus().name()
        );
    }

    public record PublishTaskRequest(
            Long assignmentId,
            String title,
            String description,
            LocalDate dueDate
    ) {}

    public record PublishedTask(
            Long id,
            Long assignmentId,
            String title,
            String description,
            LocalDate dueDate,
            String status
    ) {}
}
