package com.tasklink.backend.attendance;

import com.tasklink.backend.api.ApiPage;
import com.tasklink.backend.audit.AuditReason;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class IncidentController {

    private static final String ASSIGNMENT = "/api/teacher/teaching-assignments/{assignmentId}/incidents";
    private final IncidentService incidents;

    public IncidentController(IncidentService incidents) {
        this.incidents = incidents;
    }

    @PostMapping(ASSIGNMENT)
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentService.Entry register(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @Valid @RequestBody RegisterRequest request
    ) {
        return incidents.register(jwt, assignmentId, request.studentUid(), request.date(), request.description());
    }

    @GetMapping(ASSIGNMENT)
    public List<IncidentService.Entry> listForTeacher(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return incidents.listForTeacher(jwt, assignmentId, date);
    }

    @PutMapping(ASSIGNMENT + "/{id}")
    public IncidentService.Entry edit(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @PathVariable long id,
            @Valid @RequestBody EditRequest request
    ) {
        return incidents.edit(jwt, assignmentId, id, request.date(), request.description(), request.reason());
    }

    @DeleteMapping(ASSIGNMENT + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @PathVariable long id,
            @Valid @RequestBody AuditReason request
    ) {
        incidents.delete(jwt, assignmentId, id, request.reason());
    }

    @GetMapping("/api/admin/incidents")
    public ApiPage<IncidentService.Entry> listForAdmin(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size
    ) {
        return incidents.listForAdmin(jwt, page, size);
    }

    @GetMapping("/api/tutor/students/{studentUid}/incidents")
    public List<IncidentService.Entry> listForGuardian(
            @AuthenticationPrincipal Jwt jwt, @PathVariable String studentUid
    ) {
        return incidents.listForGuardian(jwt, studentUid);
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 128) String studentUid, @NotNull LocalDate date,
            @NotBlank @Size(max = 2000) String description
    ) {}
    public record EditRequest(
            @NotNull LocalDate date, @NotBlank @Size(max = 2000) String description,
            @NotBlank @Size(max = 1000) String reason
    ) {}
}
