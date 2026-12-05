package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.util.Objects;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TaskSubmissionService {

    private final TaskSubmissionRepository submissions;
    private final AcademicTaskRepository tasks;
    private final UserAccountRepository accounts;
    private final StudentEnrollmentRepository enrollments;
    private final TaskSubmissionAttachmentRepository attachments;

    public TaskSubmissionService(
            TaskSubmissionRepository submissions,
            AcademicTaskRepository tasks,
            UserAccountRepository accounts,
            StudentEnrollmentRepository enrollments,
            TaskSubmissionAttachmentRepository attachments
    ) {
        this.submissions = submissions;
        this.tasks = tasks;
        this.accounts = accounts;
        this.enrollments = enrollments;
        this.attachments = attachments;
    }

    @Transactional
    public Receipt submit(Jwt jwt, long taskId, String comment, MultipartFile file) {
        if (!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            throw accessDenied();
        }

        // envíos simultáneos de la misma cuenta.
        UserAccount student = accounts.findByUidForUpdate(jwt.getSubject())
                .filter(account -> account.isActive()
                        && account.getRole() == AccountRole.ESTUDIANTE)
                .orElseThrow(TaskSubmissionService::accessDenied);

        AcademicTask task = tasks.findById(taskId)
                .filter(item -> item.getStatus() == AcademicTask.Status.PUBLICADA)
                .filter(item -> enrollments.existsByStudentAndSection(
                        student, item.getAssignment().getSection()
                ))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La tarea no está disponible."
                ));

        var existing = submissions.findByTask_IdAndStudent_Uid(taskId, student.getUid());
        if (existing.isPresent()) {
            return receipt(existing.get(), taskId, false);
        }

        Instant submittedAt = Instant.now();
        LocalDate submissionDate = LocalDate.ofInstant(submittedAt, ZoneId.systemDefault());
        TaskSubmission.Status status = submissionDate.isAfter(task.getDueDate())
                ? TaskSubmission.Status.ENTREGADA_TARDE
                : TaskSubmission.Status.ENTREGADA;

        String cleanComment = comment == null ? "" : comment.strip();
        TaskSubmission saved = submissions.saveAndFlush(
                new TaskSubmission(task, student, cleanComment, submittedAt, status)
        );

        if (file != null) {
            saveAttachment(saved, file);
        }

        return receipt(saved, taskId, true);
    }

    private void saveAttachment(TaskSubmission submission, MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo está vacío.");
        }

        if (file.getSize() > 10L * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera los 10 MB."
            );
        }

        String path = Objects.toString(file.getOriginalFilename(), "").replace('\\', '/');
        String fileName = path.substring(path.lastIndexOf('/') + 1)
                .replaceAll("\\p{Cntrl}", "")
                .strip();

        if (fileName.isEmpty() || fileName.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El nombre del archivo no es válido."
            );
        }

        try {
            attachments.saveAndFlush(
                    new TaskSubmissionAttachment(submission, fileName, file.getBytes())
            );
        } catch (IOException error) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "No se pudo leer el archivo.", error
            );
        }
    }

    private static Receipt receipt(TaskSubmission submission, long taskId, boolean created) {
        return new Receipt(
                submission.getId(), taskId, submission.getComment(),
                submission.getSubmittedAt(), submission.getStatus(), created
        );
    }

    private static ResponseStatusException accessDenied() {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "La entrega requiere una cuenta de estudiante activa y verificada."
        );
    }

    public record Receipt(
            Long id,
            long taskId,
            String comment,
            Instant submittedAt,
            TaskSubmission.Status status,
            boolean created
    ) {}

    @Transactional(readOnly = true)
    public SubmissionDetail getOwnSubmission(Jwt jwt, long taskId) {
        TaskSubmission submission = ownSubmission(jwt, taskId);
        TaskSubmissionAttachment attachment = attachments.findById(submission.getId())
                .orElse(null);
        String fileName = attachment == null ? null : attachment.getFileName();
        Long fileSize = attachment == null ? null : (long) attachment.getContent().length;
        String fileType = attachment == null ? null : fileType(fileName);

        return new SubmissionDetail(
                submission.getComment(),
                submission.getSubmittedAt(),
                submission.getStatus(),
                fileName,
                fileSize,
                fileType,
                submission.getGrade(),
                submission.getFeedback()
        );
    }

    @Transactional(readOnly = true)
    public Attachment getOwnAttachment(Jwt jwt, long taskId) {
        TaskSubmission submission = ownSubmission(jwt, taskId);
        TaskSubmissionAttachment attachment = attachments.findById(submission.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La entrega no tiene un adjunto."
                ));
        return new Attachment(attachment.getFileName(), attachment.getContent());
    }

    private TaskSubmission ownSubmission(Jwt jwt, long taskId) {
        if (!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            throw accessDenied();
        }

        UserAccount student = accounts.findById(jwt.getSubject())
                .filter(account -> account.isActive()
                        && account.getRole() == AccountRole.ESTUDIANTE)
                .orElseThrow(TaskSubmissionService::accessDenied);

        return submissions.findByTask_IdAndStudent_Uid(taskId, student.getUid())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No hay una entrega registrada para esta tarea."
                ));
    }

    private static String fileType(String fileName) {
        int extension = fileName.lastIndexOf('.');
        if (extension < 0 || extension == fileName.length() - 1) {
            return "Archivo";
        }
        return fileName.substring(extension + 1).toUpperCase(Locale.ROOT);
    }

    public record SubmissionDetail(
            String comment,
            Instant submittedAt,
            TaskSubmission.Status status,
            String attachmentName,
            Long attachmentSizeBytes,
            String attachmentType,
            Integer grade,
            String feedback
    ) {}

    public record Attachment(String filename, byte[] bytes) {}


}
