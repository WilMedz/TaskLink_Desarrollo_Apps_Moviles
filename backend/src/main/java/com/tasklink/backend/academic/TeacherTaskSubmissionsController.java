package com.tasklink.backend.academic;

import com.tasklink.backend.audit.AuditReason;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/tasks/{taskId}/submissions")
public class TeacherTaskSubmissionsController {

    private final TeacherTaskSubmissionsService submissions;

    public TeacherTaskSubmissionsController(TeacherTaskSubmissionsService submissions) {
        this.submissions = submissions;
    }

    @GetMapping
    public List<TeacherTaskSubmission> list(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long taskId
    ) {
        return submissions.list(jwt, taskId);
    }

    @GetMapping("/{submissionId}/attachment")
    public ResponseEntity<byte[]> download(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long taskId, @PathVariable long submissionId
    ) {
        var attachment = submissions.download(jwt, taskId, submissionId);
        var disposition = ContentDisposition.attachment()
                .filename(attachment.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(attachment.bytes());
    }

    @PutMapping("/{submissionId}/grade")
    public TeacherTaskSubmissionsService.Grade grade(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long taskId, @PathVariable long submissionId,
            @Valid @RequestBody GradeRequest request
    ) {
        return submissions.grade(jwt, taskId, submissionId, request.grade().intValueExact(), request.feedback(), request.reason());
    }

    @DeleteMapping("/{submissionId}/grade")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGrade(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long taskId, @PathVariable long submissionId,
            @Valid @RequestBody AuditReason request
    ) {
        submissions.deleteGrade(jwt, taskId, submissionId, request.reason());
    }

    public record GradeRequest(
            @NotNull @Min(0) @Max(20) @Digits(integer = 2, fraction = 0) BigDecimal grade,
            @Size(max = 1000) String feedback,
            @Size(max = 1000) String reason
    ) {}

}
