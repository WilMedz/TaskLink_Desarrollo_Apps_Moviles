package com.tasklink.backend.academic;

import com.tasklink.backend.push.AcademicNotifications;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccountRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.HashMap;
@Service
public class AcademicTaskService {

    private final AcademicTaskRepository tasks;
    private final TeachingAssignmentRepository assignments;
    private final UserAccountRepository accounts;
    private final TaskSubmissionRepository submissions;
    private final AcademicNotifications notifications;


    public AcademicTaskService(
            AcademicTaskRepository tasks,
            TeachingAssignmentRepository assignments,
            UserAccountRepository accounts,
            TaskSubmissionRepository submissions,
            AcademicNotifications notifications
    ) {
        this.tasks = tasks;
        this.assignments = assignments;
        this.accounts = accounts;
        this.submissions = submissions;
        this.notifications = notifications;
    }

    @Transactional
    public AcademicTask publish(
            Jwt jwt,
            Long assignmentId,
            String title,
            String description,
            LocalDate dueDate
    ) {
        if (!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            throw teacherAccessDenied("La publicación");
        }

        String teacherUid = jwt.getSubject();
        accounts.findByUidForUpdate(teacherUid)
                .filter(account -> account.isActive()
                        && account.getRole() == AccountRole.DOCENTE)
                .orElseThrow(() -> teacherAccessDenied("La publicación"));

        if (assignmentId == null || assignmentId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selecciona una asignación."
            );
        }

        String cleanTitle = title == null ? "" : title.strip();
        if (cleanTitle.isEmpty() || cleanTitle.length() > 120) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Escribe un título de 1 a 120 caracteres."
            );
        }

        if (dueDate == null || dueDate.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La fecha límite debe ser hoy o posterior."
            );
        }

        TeachingAssignment assignment = assignments.findByIdAndTeacher_Uid(assignmentId, teacherUid)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La asignación no está disponible."
                ));

        String cleanDescription = description == null ? "" : description.strip();
        var task = tasks.saveAndFlush(new AcademicTask(assignment, cleanTitle, cleanDescription, dueDate));
        notifications.taskPublished(assignment);
        return task;
    }

    @Transactional(readOnly = true)
    public List<AcademicTask> listForTeacher(Jwt jwt, Long assignmentId) {
        String teacherUid = jwt.getSubject();
        boolean verified = Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"));
        boolean activeTeacher = accounts.findById(teacherUid)
                .map(account -> account.isActive() && account.getRole() == AccountRole.DOCENTE)
                .orElse(false);
        if (!verified || !activeTeacher) {
            throw teacherAccessDenied("La consulta");
        }

        if (assignments.findByIdAndTeacher_Uid(assignmentId, teacherUid).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "La asignación no está disponible."
            );
        }

        return tasks.findByAssignment_IdAndStatusOrderByDueDateDescIdDesc(
                assignmentId, AcademicTask.Status.PUBLICADA
        );
    }

    @Transactional(readOnly = true)
    public List<StudentTask> listForStudent(Jwt jwt) {
        if (!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            throw studentAccessDenied();
        }

        String studentUid = jwt.getSubject();
        accounts.findById(studentUid)
                .filter(account -> account.isActive()
                        && account.getRole() == AccountRole.ESTUDIANTE)
                .orElseThrow(AcademicTaskService::studentAccessDenied);

        var statusByTaskId = new HashMap<Long, TaskSubmission.Status>();
        for (TaskSubmission submission : submissions.findAllByStudent_Uid(studentUid)) {
            statusByTaskId.put(submission.getTaskId(), submission.getStatus());
        }

        return tasks.findForStudent(studentUid, AcademicTask.Status.PUBLICADA)
                .stream()
                .map(task -> {
                    TeachingAssignment assignment = task.getAssignment();
                    SchoolSection section = assignment.getSection();

                    return new StudentTask(
                            task.getId(),
                            task.getTitle(),
                            task.getDescription(),
                            task.getDueDate(),
                            assignment.getCourse().getName(),
                            section.getGrade(),
                            section.getName(),
                            section.getSchoolYear(),
                            statusByTaskId.get(task.getId())
                    );
                })
                .toList();
    }

    private static ResponseStatusException teacherAccessDenied(String action) {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                action + " requiere una cuenta de docente activa y verificada."
        );
    }

    private static ResponseStatusException studentAccessDenied() {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "La consulta requiere una cuenta de estudiante activa y verificada."
        );
    }

    public record StudentTask(
            Long id,
            String title,
            String description,
            LocalDate dueDate,
            String courseName,
            String grade,
            String sectionName,
            int schoolYear,
            TaskSubmission.Status submissionStatus

    ) {}
}
