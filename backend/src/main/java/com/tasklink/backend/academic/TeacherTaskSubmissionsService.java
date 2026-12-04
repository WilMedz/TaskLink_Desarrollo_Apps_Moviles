package com.tasklink.backend.academic;

import com.tasklink.backend.push.AcademicNotifications;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.audit.AuditLog;
import com.tasklink.backend.audit.AuditTrail;
import com.tasklink.backend.security.AcademicAccess;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TeacherTaskSubmissionsService {

    private final AcademicAccess access;
    private final AcademicTaskRepository tasks;
    private final TaskSubmissionRepository submissions;
    private final TaskSubmissionAttachmentRepository attachments;
    private final AuditTrail audit;
    private final AcademicNotifications notifications;

    public TeacherTaskSubmissionsService(
            AcademicAccess access,
            AcademicTaskRepository tasks,
            TaskSubmissionRepository submissions,
            TaskSubmissionAttachmentRepository attachments,
            AuditTrail audit, AcademicNotifications notifications
    ) {
        this.access = access;
        this.tasks = tasks;
        this.submissions = submissions;
        this.attachments = attachments;
        this.audit = audit;
        this.notifications = notifications;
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
    public Grade grade(Jwt jwt, long taskId, long submissionId, int grade, String feedback, String reason) {
        UserAccount teacher = requireOwnedTask(jwt, taskId);
        TaskSubmission submission = submissions.findByIdAndTask_Id(submissionId, taskId)
                .orElseThrow(TeacherTaskSubmissionsService::submissionNotFound);
        String cleanFeedback = feedback == null ? "" : feedback.strip();
        Integer previous = submission.getGrade();
        if (previous != null) {
            if (previous == grade && Objects.equals(Objects.toString(submission.getFeedback(), ""), cleanFeedback)) {
                return new Grade(grade, cleanFeedback);
            }
            audit.record(teacher, AuditLog.Action.EDITAR, AuditLog.EntityType.TASK_SUBMISSION, submissionId, reason);
        }
        submission.grade(grade, cleanFeedback);
        notifications.gradePublished(submission.getStudent());
        return new Grade(grade, cleanFeedback);
    }

    @Transactional
    public void deleteGrade(Jwt jwt, long taskId, long submissionId, String reason) {
        UserAccount teacher = requireOwnedTask(jwt, taskId);
        TaskSubmission submission = submissions.findByIdAndTask_Id(submissionId, taskId)
                .orElseThrow(TeacherTaskSubmissionsService::submissionNotFound);
        AuditTrail.requireReason(reason);
        if (submission.getGrade() != null) {
            audit.record(teacher, AuditLog.Action.ELIMINAR, AuditLog.EntityType.TASK_SUBMISSION, submissionId, reason);
            submission.clearGrade();
        }
    }

    private UserAccount requireOwnedTask(Jwt jwt, long taskId) {
        UserAccount teacher = access.requireRole(jwt, AccountRole.DOCENTE);
        if (!tasks.existsByIdAndStatusAndAssignment_Teacher_Uid(taskId, AcademicTask.Status.PUBLICADA, teacher.getUid())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La tarea no está disponible.");
        }
        return teacher;
    }

    private static ResponseStatusException submissionNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "La entrega no está disponible.");
    }

    public record Attachment(String filename, byte[] bytes) {}

    public record Grade(int grade, String feedback) {}
}
