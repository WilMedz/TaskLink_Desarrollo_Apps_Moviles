package com.tasklink.backend;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.audit.AuditLog;
import com.tasklink.backend.audit.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminAccountsDeletionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private AuditLogRepository auditLogs;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void adminCanDeleteAnotherAccountAndTheUidIsAudited() throws Exception {
        create("delete-admin", AccountRole.ADMIN);
        create("delete-target", AccountRole.TUTOR);

        mockMvc.perform(
                        delete("/api/admin/accounts/{uid}", "delete-target")
                                .with(jwt().jwt(token -> token
                                        .subject("delete-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"reason":"Cuenta duplicada"}
                                        """)
                )
                .andExpect(status().isNoContent());

        assertFalse(accounts.existsById("delete-target"));
        AuditLog entry = auditLogs.findAllByOrderByRecordedAtDescIdDesc(PageRequest.of(0, 20))
                .getContent().stream()
                .filter(log -> "delete-target".equals(log.getEntityUid()))
                .findFirst()
                .orElseThrow();
        assertEquals(AuditLog.EntityType.USER_ACCOUNT, entry.getEntityType());
        assertEquals(AuditLog.Action.ELIMINAR, entry.getAction());
        assertEquals("Cuenta duplicada", entry.getReason());
    }

    @Test
    void administratorCannotDeleteTheirOwnAccount() throws Exception {
        create("delete-self-admin", AccountRole.ADMIN);

        mockMvc.perform(
                        delete("/api/admin/accounts/{uid}", "delete-self-admin")
                                .with(jwt().jwt(token -> token
                                        .subject("delete-self-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"reason":"Prueba de protección"}
                                        """)
                )
                .andExpect(status().isForbidden());

        assertTrue(accounts.existsById("delete-self-admin"));
    }

    @Test
    void requestWithoutReasonIsRejected() throws Exception {
        create("delete-validation-admin", AccountRole.ADMIN);
        create("delete-validation-target", AccountRole.TUTOR);

        mockMvc.perform(
                        delete("/api/admin/accounts/{uid}", "delete-validation-target")
                                .with(jwt().jwt(token -> token
                                        .subject("delete-validation-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest());

        assertTrue(accounts.existsById("delete-validation-target"));
    }

    @Test
    void deletingAccountCleansItsAcademicFamilyAndPushDependencies() throws Exception {
        create("delete-rel-admin", AccountRole.ADMIN);
        create("delete-rel-target", AccountRole.TUTOR);
        create("delete-rel-student", AccountRole.ESTUDIANTE);
        create("delete-rel-guardian", AccountRole.TUTOR);

        jdbc.update("insert into courses(name, name_key) values (?, ?)", "Cleanup course", "cleanup-course");
        long courseId = jdbc.queryForObject(
                "select id from courses where name_key = ?",
                Long.class,
                "cleanup-course"
        );
        jdbc.update("""
                insert into school_sections(school_year, school_period, grade, name, grade_key, name_key)
                values (2026, '2026-1', '4', 'A', '4', 'a')
                """);
        long sectionId = jdbc.queryForObject(
                "select id from school_sections where school_year = 2026 and name_key = 'a'",
                Long.class
        );
        jdbc.update(
                "insert into teaching_assignments(teacher_uid, course_id, section_id) values (?, ?, ?)",
                "delete-rel-target",
                courseId,
                sectionId
        );
        long assignmentId = jdbc.queryForObject(
                "select id from teaching_assignments where teacher_uid = ?",
                Long.class,
                "delete-rel-target"
        );
        jdbc.update(
                "insert into student_enrollments(student_uid, section_id) values (?, ?)",
                "delete-rel-target",
                sectionId
        );
        jdbc.update("""
                insert into guardian_student_links(guardian_uid, student_uid, linked_at)
                values ('delete-rel-target', 'delete-rel-student', current_timestamp)
                """);
        jdbc.update("""
                insert into guardian_student_links(guardian_uid, student_uid, linked_at)
                values ('delete-rel-guardian', 'delete-rel-target', current_timestamp)
                """);
        jdbc.update(
                "insert into tasklink_push_device(token_hash, token_value, uid) values (?, ?, ?)",
                "0".repeat(64),
                "push-token",
                "delete-rel-target"
        );
        jdbc.update("""
                insert into tasklink_notice(recipient_uid, recipient_role, kind, title, message)
                values ('delete-rel-target', 'TUTOR', 'TEST', 'Aviso', 'Prueba')
                """);
        jdbc.update("""
                insert into class_schedules(teaching_assignment_id, day_of_week, start_time, end_time, room)
                values (?, 'MONDAY', '08:00', '09:00', 'Aula 1')
                """, assignmentId);
        jdbc.update("""
                insert into academic_tasks(teaching_assignment_id, title, description, due_date, status)
                values (?, 'Tarea', 'Descripción', current_date, 'PUBLICADA')
                """, assignmentId);
        long taskId = jdbc.queryForObject(
                "select id from academic_tasks where teaching_assignment_id = ?",
                Long.class,
                assignmentId
        );
        jdbc.update("""
                insert into task_submissions(task_id, student_uid, comment, submitted_at, status)
                values (?, 'delete-rel-target', 'Entrega', current_timestamp, 'ENTREGADA')
                """, taskId);
        long submissionId = jdbc.queryForObject(
                "select id from task_submissions where task_id = ?",
                Long.class,
                taskId
        );
        jdbc.update("""
                insert into task_submission_attachments(submission_id, file_name, content)
                values (?, 'evidencia.pdf', ?)
                """, submissionId, new byte[]{1});
        jdbc.update("""
                insert into course_materials(
                    teaching_assignment_id, title, file_name, content_type, file_content, published_at
                )
                values (?, 'Material', 'guia.pdf', 'application/pdf', ?, current_timestamp)
                """, assignmentId, new byte[]{1});
        jdbc.update("""
                insert into attendance_records(teaching_assignment_id, student_uid, attendance_date, status)
                values (?, 'delete-rel-target', current_date, 'PRESENTE')
                """, assignmentId);
        long attendanceId = jdbc.queryForObject(
                "select id from attendance_records where teaching_assignment_id = ?",
                Long.class,
                assignmentId
        );
        jdbc.update("""
                insert into absence_justifications(
                    attendance_id, guardian_uid, file_name, content_type, file_content, submitted_at
                )
                values (?, 'delete-rel-target', 'justificacion.pdf', 'application/pdf', ?, current_timestamp)
                """, attendanceId, new byte[]{1});
        jdbc.update("""
                insert into incident_records(
                    teaching_assignment_id, student_uid, description, incident_date, recorded_at
                )
                values (?, 'delete-rel-target', 'Incidencia', current_date, current_timestamp)
                """, assignmentId);
        jdbc.update("""
                insert into guardian_notices(
                    teaching_assignment_id, student_uid, guardian_uid, message, sent_at
                )
                values (?, 'delete-rel-student', 'delete-rel-target', 'Aviso', current_timestamp)
                """, assignmentId);

        mockMvc.perform(
                        delete("/api/admin/accounts/{uid}", "delete-rel-target")
                                .with(jwt().jwt(token -> token.subject("delete-rel-admin")))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"reason":"Eliminación solicitada"}
                                        """)
                )
                .andExpect(status().isNoContent());

        assertFalse(accounts.existsById("delete-rel-target"));
        for (String table : new String[]{
                "student_enrollments", "teaching_assignments", "guardian_student_links",
                "tasklink_push_device", "tasklink_notice", "class_schedules", "academic_tasks",
                "task_submissions", "task_submission_attachments", "course_materials",
                "attendance_records", "absence_justifications", "incident_records", "guardian_notices"
        }) {
            assertEquals(0, jdbc.queryForObject(
                    "select count(*) from " + table,
                    Integer.class
            ), table);
        }
    }

    private void create(String uid, AccountRole role) {
        accounts.saveAndFlush(new UserAccount(uid, role));
    }
}
