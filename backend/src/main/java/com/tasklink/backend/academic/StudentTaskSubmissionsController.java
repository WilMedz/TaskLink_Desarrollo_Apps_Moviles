package com.tasklink.backend.academic;

import java.nio.charset.StandardCharsets;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;

@RestController
public class StudentTaskSubmissionsController {

    private final TaskSubmissionService submissions;

    public StudentTaskSubmissionsController(TaskSubmissionService submissions) {
        this.submissions = submissions;
    }

    @PostMapping("/api/student/tasks/{taskId}/submissions")
    public ResponseEntity<TaskSubmissionService.Receipt> submit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("taskId") long taskId,
            @RequestBody(required = false) SubmissionRequest request
    ) {
        String comment = request == null ? null : request.comment();
        var receipt = submissions.submit(jwt, taskId, comment, null);
        HttpStatus status = receipt.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(receipt);
    }

    @PostMapping(
            value = "/api/student/tasks/{taskId}/submissions",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<TaskSubmissionService.Receipt> submitWithAttachment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("taskId") long taskId,
            @RequestParam(value = "comment", required = false) String comment,
            @RequestParam("attachment") MultipartFile attachment
    ) {
        var receipt = submissions.submit(jwt, taskId, comment, attachment);
        HttpStatus status = receipt.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(receipt);
    }

    public record SubmissionRequest(String comment) {}

    @GetMapping("/api/student/tasks/{taskId}/submission")
    public TaskSubmissionService.SubmissionDetail getOwnSubmission(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("taskId") long taskId
    ) {
        return submissions.getOwnSubmission(jwt, taskId);
    }

    @GetMapping("/api/student/tasks/{taskId}/submission/attachment")
    public ResponseEntity<byte[]> downloadOwnAttachment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("taskId") long taskId
    ) {
        var attachment = submissions.getOwnAttachment(jwt, taskId);
        var disposition = ContentDisposition.attachment()
                .filename(attachment.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(attachment.bytes());
    }
}