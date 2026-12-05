package com.tasklink.backend.push;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.academic.StudentEnrollmentRepository;
import com.tasklink.backend.academic.TeachingAssignment;
import com.tasklink.backend.family.GuardianStudentLinkRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AcademicNotifications {
    private final JdbcTemplate jdbc;
    private final StudentEnrollmentRepository enrollments;
    private final GuardianStudentLinkRepository links;

    public AcademicNotifications(JdbcTemplate jdbc, StudentEnrollmentRepository enrollments,
                                 GuardianStudentLinkRepository links) {
        this.jdbc = jdbc;
        this.enrollments = enrollments;
        this.links = links;
    }

    public void taskPublished(TeachingAssignment assignment) {
        enrollments.findBySection_IdAndStudent_RoleAndStudent_ActiveTrueOrderByIdAsc(
                assignment.getSection().getId(), AccountRole.ESTUDIANTE
        ).forEach(enrollment -> queue(enrollment.getStudent(), AccountRole.ESTUDIANTE, null,
                "TASK_PUBLISHED", "Nueva tarea", "Tienes una nueva tarea en tu sección."));
    }

    public void gradePublished(UserAccount student) {
        queue(student, AccountRole.ESTUDIANTE, null, "TASK_GRADED",
                "Tarea calificada", "Revisa la actualización de tu entrega en TaskLink.");
    }

    public void guardianNotice(UserAccount student, UserAccount guardian) {
        queue(guardian, AccountRole.TUTOR, student.getUid(), "GUARDIAN_NOTICE",
                "Aviso del docente", "Nuevo aviso para " + fullName(student) + ".");
    }

    public void incident(UserAccount student) {
        links.findByStudent_UidOrderByIdAsc(student.getUid()).forEach(link ->
                queue(link.getGuardian(), AccountRole.TUTOR, student.getUid(), "INCIDENT",
                        "Incidencia registrada", "Hay una actualización de convivencia para " + fullName(student) + "."));
    }

    public void evidenceUploaded(UserAccount teacher) {
        queue(teacher, AccountRole.DOCENTE, null, "JUSTIFICATION_SUBMITTED",
                "Justificación pendiente", "Recibiste una evidencia para revisar en Asistencia.");
    }

    private void queue(UserAccount account, AccountRole role, String studentUid,
                       String kind, String title, String message) {
        if (!account.isActive() || account.getRole() != role) return;
        jdbc.update("""
                insert into tasklink_notice(recipient_uid, recipient_role, student_uid, kind, title, message)
                values (?, ?, ?, ?, ?, ?)
                """, account.getUid(), role.name(), studentUid, kind, title, message);
    }

    public List<Notice> recent(String uid, AccountRole role) {
        return jdbc.query("""
                select id, kind, title, message, created_at
                from tasklink_notice n
                where recipient_uid = ? and recipient_role = ?
                  and (student_uid is null or exists (
                   select 1 from guardian_student_links g
                     join user_accounts s on s.firebase_uid = g.student_uid
                    where g.guardian_uid = n.recipient_uid and g.student_uid = n.student_uid
                      and s.active and s.account_role = 'ESTUDIANTE'
                  ))
                order by id desc limit 30
                """, (row, index) -> new Notice(row.getLong("id"), row.getString("kind"),
                row.getString("title"), row.getString("message"), row.getObject("created_at", OffsetDateTime.class)),
                uid, role.name());
    }

    public void register(String uid, String token) {
        jdbc.update("merge into tasklink_push_device(token_hash, token_value, uid) key(token_hash) values (?, ?, ?)",
                tokenHash(token), token, uid);
    }

    public void unregister(String uid, String token) {
        jdbc.update("delete from tasklink_push_device where token_hash = ? and uid = ?", tokenHash(token), uid);
    }

    public void unregisterAll(String uid) {
        jdbc.update("delete from tasklink_push_device where uid = ?", uid);
    }

    public void deleteAccountData(String uid) {
        unregisterAll(uid);
        jdbc.update("delete from tasklink_notice where recipient_uid = ? or student_uid = ?", uid, uid);
    }

    private static String tokenHash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String fullName(UserAccount student) {
        return student.getDisplayName() == null || student.getDisplayName().isBlank()
                ? "tu estudiante vinculado" : student.getDisplayName();
    }

    public record Notice(long id, String kind, String title, String message, OffsetDateTime createdAt) {}
}
