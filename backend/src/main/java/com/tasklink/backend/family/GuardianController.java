package com.tasklink.backend.family;

import com.tasklink.backend.api.ApiPage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestController
public class GuardianController {

    private final GuardianService guardians;

    public GuardianController(GuardianService guardians) {
        this.guardians = guardians;
    }

    @PostMapping("/api/admin/guardian-links")
    @ResponseStatus(HttpStatus.CREATED)
    public GuardianService.Link link(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LinkRequest request) {
        return guardians.link(jwt, request.guardianUid(), request.studentUid());
    }

    @DeleteMapping("/api/admin/guardian-links/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        guardians.unlink(jwt, id);
    }

    @GetMapping("/api/admin/guardian-links")
    public ApiPage<GuardianService.Link> listLinks(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size
    ) {
        return guardians.listLinks(jwt, page, size);
    }

    @GetMapping("/api/tutor/students")
    public List<GuardianService.Child> children(@AuthenticationPrincipal Jwt jwt) {
        return guardians.children(jwt);
    }

    @PostMapping("/api/teacher/teaching-assignments/{assignmentId}/guardian-notices")
    @ResponseStatus(HttpStatus.CREATED)
    public GuardianService.NoticeDelivery sendNotice(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @Valid @RequestBody NoticeRequest request
    ) {
        return guardians.sendNotice(jwt, assignmentId, request.studentUid(), request.message());
    }

    @GetMapping("/api/tutor/notices")
    public ApiPage<GuardianService.Notice> listNotices(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size
    ) {
        return guardians.listNotices(jwt, page, size);
    }

    @GetMapping("/api/teacher/teaching-assignments/{assignmentId}/guardian-notices")
    public List<GuardianService.Notice> listNoticesForTeacher(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId
    ) {
        return guardians.listNoticesForTeacher(jwt, assignmentId);
    }

    @PutMapping("/api/tutor/notices/{id}/read")
    public GuardianService.Notice markRead(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody NoticeReplyRequest request
    ) {
        return guardians.markRead(jwt, id, request.guardianReply());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidRequest(MethodArgumentNotValidException error) {
        String detail = error.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(message -> message != null && !message.isBlank())
                .findFirst()
                .orElse("La solicitud del aviso no es válida.");
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }

    public record LinkRequest(
            @NotBlank @Size(max = 128) String guardianUid,
            @NotBlank @Size(max = 128) String studentUid
    ) {}

    public record NoticeRequest(
            @NotBlank @Size(max = 128) String studentUid,
            @NotBlank @Size(max = 2000) String message
    ) {}

    public record NoticeReplyRequest(
            @NotBlank(message = "La respuesta del tutor es obligatoria.")
            @Size(max = 2000, message = "La respuesta no debe superar 2000 caracteres.")
            String guardianReply
    ) {}
}
