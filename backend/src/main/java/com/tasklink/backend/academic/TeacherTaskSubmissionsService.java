package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccountRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TeacherTaskSubmissionsService {

    private final UserAccountRepository accounts;
    private final AcademicTaskRepository tasks;
    private final TaskSubmissionRepository submissions;
    private final TaskSubmissionAttachmentRepository attachments;

    public TeacherTaskSubmissionsService(
            UserAccountRepository accounts,
            AcademicTaskRepository tasks,
            TaskSubmissionRepository submissions,
            TaskSubmissionAttachmentRepository attachments
    ) {
        this.accounts = accounts;
        this.tasks = tasks;
        this.submissions = submissions;
        this.attachments = attachments;
    }

    @Transactional(readOnly = true)
    public List<TeacherTaskSubmission> list(Jwt jwt, long taskId) {
        requireOwnedTask(jwt, taskId);
        return submissions.findForReview(taskId);
    }

    @Transactional(readOnly = true)
    public Attachment download(Jwt jwt, long taskId, long submissionId) {
        requireOwnedTask(jwt, taskId);
        if (!submissions.existsByIdAndTask_Id(submissionId, taskId)) {
            throw submissionNotFound();
        }
        return attachments.findById(submissionId)
                .map(file -> new Attachment(file.getFileName(), file.getContent()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La entrega no tiene un adjunto."
                ));
    }

    @Transactional
    public Grade grade(Jwt jwt, long taskId, long submissionId, int grade, String feedback) {
        requireOwnedTask(jwt, taskId);
        TaskSubmission submission = submissions.findByIdAndTask_Id(submissionId, taskId)
                .orElseThrow(TeacherTaskSubmissionsService::submissionNotFound);
        String cleanFeedback = feedback == null ? "" : feedback.strip();
        submission.grade(grade, cleanFeedback);
        return new Grade(grade, cleanFeedback);
    }

    private void requireOwnedTask(Jwt jwt, long taskId) {
        boolean verified = Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"));
        String uid = jwt.getSubject();
        if (!verified || accounts.findById(uid)
                .filter(account -> account.isActive() && account.getRole() == AccountRole.DOCENTE)
                .isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "La revisión requiere una cuenta docente activa y verificada."
            );
        }
        if (!tasks.existsByIdAndStatusAndAssignment_Teacher_Uid(taskId, AcademicTask.Status.PUBLICADA, uid)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La tarea no está disponible.");
        }
    }

    private static ResponseStatusException submissionNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "La entrega no está disponible.");
    }

    public record Attachment(String filename, byte[] bytes) {}

    public record Grade(int grade, String feedback) {}
}
