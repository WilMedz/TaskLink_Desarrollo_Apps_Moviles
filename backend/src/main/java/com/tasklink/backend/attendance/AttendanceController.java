package com.tasklink.backend.attendance;

import com.tasklink.backend.academic.files.AcademicFileHttp;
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
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class AttendanceController {

    private static final String ASSIGNMENT = "/api/teacher/teaching-assignments/{assignmentId}";
    private static final String ATTENDANCE = ASSIGNMENT + "/attendance";
    private static final String JUSTIFICATION = ATTENDANCE + "/{id}/justification";

    private final AttendanceService attendance;

    public AttendanceController(AttendanceService attendance) {
        this.attendance = attendance;
    }

    @PostMapping(ATTENDANCE)
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceService.Entry register(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @Valid @RequestBody RegisterRequest request
    ) {
        return attendance.register(jwt, assignmentId, request.studentUid(), request.date(), request.status());
    }

    @GetMapping(ATTENDANCE)
    public List<AttendanceService.Entry> listForTeacher(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return attendance.listForTeacher(jwt, assignmentId, date);
    }

    @GetMapping("/api/student/attendance")
    public ApiPage<AttendanceService.Entry> listForStudent(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) List<AttendanceRecord.Status> status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size
    ) {
        return attendance.listForStudent(jwt, status, page, size);
    }

    @GetMapping("/api/tutor/students/{studentUid}/attendance")
    public ApiPage<AttendanceService.Entry> listForGuardian(
            @AuthenticationPrincipal Jwt jwt, @PathVariable String studentUid,
            @RequestParam(required = false) List<AttendanceRecord.Status> status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size
    ) {
        return attendance.listForGuardian(jwt, studentUid, status, page, size);
    }

    @PutMapping(ATTENDANCE + "/{id}")
    public AttendanceService.Entry edit(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @PathVariable long id,
            @Valid @RequestBody EditRequest request
    ) {
        return attendance.edit(jwt, assignmentId, id, request.status(), request.reason());
    }

    @DeleteMapping(ATTENDANCE + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @PathVariable long id,
            @Valid @RequestBody AuditReason request
    ) {
        attendance.delete(jwt, assignmentId, id, request.reason());
    }

    @PostMapping(value = "/api/tutor/attendance/{id}/justification", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceService.Justification submitEvidence(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long id, @RequestParam MultipartFile file
    ) {
        return attendance.submitEvidence(jwt, id, AcademicFileHttp.read(file));
    }

    @GetMapping(ASSIGNMENT + "/justifications")
    public List<AttendanceService.PendingJustification> pending(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId
    ) {
        return attendance.pending(jwt, assignmentId);
    }

    @GetMapping(JUSTIFICATION + "/evidence")
    public ResponseEntity<byte[]> evidence(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @PathVariable long id
    ) {
        return AcademicFileHttp.download(attendance.evidence(jwt, assignmentId, id));
    }

    @PutMapping(JUSTIFICATION + "/approve")
    public AttendanceService.Justification approve(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @PathVariable long id,
            @Valid @RequestBody AuditReason request
    ) {
        return attendance.approve(jwt, assignmentId, id, request.reason());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidRequest(MethodArgumentNotValidException error) {
        String detail = error.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(message -> message != null && !message.isBlank())
                .findFirst()
                .orElse("La solicitud de asistencia no es válida.");
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 128) String studentUid, @NotNull LocalDate date,
            @NotNull AttendanceRecord.Status status
    ) {}
    public record EditRequest(
            @NotNull(message = "Selecciona un estado de asistencia.") AttendanceRecord.Status status,
            @NotBlank(message = "El motivo de la edición es obligatorio.")
            @Size(max = 1000, message = "El motivo no debe superar 1000 caracteres.")
            String reason
    ) {}
}
