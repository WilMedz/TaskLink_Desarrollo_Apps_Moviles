package com.tasklink.backend.academic.schedule;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class ClassScheduleController {

    private static final String ADMIN_SCHEDULE = "/api/admin/teaching-assignments/{assignmentId}/schedule";

    private final ClassScheduleService schedules;

    public ClassScheduleController(ClassScheduleService schedules) {
        this.schedules = schedules;
    }

    @GetMapping(ADMIN_SCHEDULE)
    @PreAuthorize("@accountAuthorization.isAdmin(authentication)")
    public List<ClassScheduleService.Slot> listForAssignment(@PathVariable long assignmentId) {
        return schedules.listForAssignment(assignmentId);
    }

    @PostMapping(ADMIN_SCHEDULE)
    @PreAuthorize("@accountAuthorization.isAdmin(authentication)")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassScheduleService.Slot create(@PathVariable long assignmentId, @Valid @RequestBody ScheduleRequest request) {
        return schedules.create(assignmentId, request.dayOfWeek(), request.startTime(), request.endTime(), request.room());
    }

    @PutMapping(ADMIN_SCHEDULE + "/{slotId}")
    @PreAuthorize("@accountAuthorization.isAdmin(authentication)")
    public ClassScheduleService.Slot update(
            @PathVariable long assignmentId, @PathVariable long slotId, @Valid @RequestBody ScheduleRequest request
    ) {
        return schedules.update(
                assignmentId, slotId, request.dayOfWeek(), request.startTime(), request.endTime(), request.room()
        );
    }

    @DeleteMapping(ADMIN_SCHEDULE + "/{slotId}")
    @PreAuthorize("@accountAuthorization.isAdmin(authentication)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long assignmentId, @PathVariable long slotId) {
        schedules.delete(assignmentId, slotId);
    }

    @GetMapping("/api/teacher/schedule")
    public List<ClassScheduleService.Slot> listForTeacher(@AuthenticationPrincipal Jwt jwt) {
        return schedules.listForTeacher(jwt);
    }

    @GetMapping("/api/student/schedule")
    public List<ClassScheduleService.Slot> listForStudent(@AuthenticationPrincipal Jwt jwt) {
        return schedules.listForStudent(jwt);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalidSchedule(IllegalArgumentException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    public record ScheduleRequest(
            @NotNull DayOfWeek dayOfWeek,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotBlank @Size(max = 80) String room
    ) {}
}
