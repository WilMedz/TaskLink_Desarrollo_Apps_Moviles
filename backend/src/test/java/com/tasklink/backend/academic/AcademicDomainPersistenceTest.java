package com.tasklink.backend.academic;

import com.tasklink.backend.academic.files.StoredAcademicFile;
import com.tasklink.backend.academic.material.CourseMaterial;
import com.tasklink.backend.academic.material.CourseMaterialRepository;
import com.tasklink.backend.academic.schedule.ClassSchedule;
import com.tasklink.backend.academic.schedule.ClassScheduleRepository;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.attendance.*;
import com.tasklink.backend.audit.AuditLog;
import com.tasklink.backend.audit.AuditLogRepository;
import com.tasklink.backend.family.GuardianNotice;
import com.tasklink.backend.family.GuardianNoticeRepository;
import com.tasklink.backend.family.GuardianStudentLink;
import com.tasklink.backend.family.GuardianStudentLinkRepository;
import jakarta.persistence.EntityManager;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:tasklink-domain-model-tests;DB_CLOSE_DELAY=-1",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@Transactional
class AcademicDomainPersistenceTest {

    private static final LocalDate SESSION_DATE = LocalDate.of(2026, 5, 20);
    private static final byte[] FILE = {10, 15, 20};

    @Autowired EntityManager entityManager;
    @Autowired UserAccountRepository accounts;
    @Autowired CourseRepository courses;
    @Autowired SchoolSectionRepository sections;
    @Autowired TeachingAssignmentRepository assignments;
    @Autowired StudentEnrollmentRepository enrollments;
    @Autowired AttendanceRecordRepository attendanceRecords;
    @Autowired AbsenceJustificationRepository justifications;
    @Autowired IncidentRecordRepository incidents;
    @Autowired GuardianStudentLinkRepository links;
    @Autowired GuardianNoticeRepository notices;
    @Autowired CourseMaterialRepository materials;
    @Autowired ClassScheduleRepository schedules;
    @Autowired AuditLogRepository audits;
    @Autowired AcademicTaskRepository tasks;
    @Autowired TaskSubmissionRepository submissions;

    private UserAccount student;
    private UserAccount guardian;
    private UserAccount teacher;
    private TeachingAssignment assignment;
    private GuardianStudentLink link;

    @BeforeEach
    void registerAcademicRelationships() {
        student = accounts.save(new UserAccount("foundation-student", AccountRole.ESTUDIANTE));
        guardian = accounts.save(new UserAccount("foundation-guardian", AccountRole.TUTOR));
        teacher = accounts.save(new UserAccount("foundation-teacher", AccountRole.DOCENTE));
        var course = courses.save(new Course("Ciencias"));
        var section = sections.save(new SchoolSection(2026, "5", "B", "2026-1"));
        assignment = assignments.save(new TeachingAssignment(teacher, course, section));
        enrollments.save(new StudentEnrollment(student, section));
        link = links.save(new GuardianStudentLink(guardian, student));
    }

    @Test
    void materialsAndScheduleAreScopedToTheEnrollment() {
        var start = LocalTime.of(9, 0);
        var end = LocalTime.of(10, 0);
        ClassSchedule slot = schedules.save(new ClassSchedule(assignment, DayOfWeek.FRIDAY, start, end, "Aula 2"));
        var file = new StoredAcademicFile("carpeta/introduccion.pdf", "application/pdf", FILE);
        CourseMaterial material = materials.save(new CourseMaterial(assignment, "Introducción", file));
        entityManager.flush();
        entityManager.clear();

        assertEquals(List.of(slot.getId()), schedules.findForEnrolledStudent(student.getUid())
                .stream().map(ClassSchedule::getId).toList());
        assertTrue(schedules.findForEnrolledStudent("other-student").isEmpty());
        assertEquals("introduccion.pdf", materials.summariesForEnrolledStudent(student.getUid()).getFirst().getFileName());
        assertArrayEquals(FILE, materials.findForEnrolledStudent(material.getId(), student.getUid())
                .orElseThrow().getFile().getContent());
        assertTrue(materials.findForEnrolledStudent(material.getId(), "other-student").isEmpty());
    }

    @Test
    void tutorCanAcknowledgeOnlyOwnNoticeAndFirstReadTimeIsRetained() {
        var notice = notices.save(new GuardianNotice(assignment, link, "Se revisó su progreso."));
        var incident = incidents.save(new IncidentRecord(assignment, student, "Registro de convivencia."));
        entityManager.flush();

        assertEquals(List.of(incident.getId()), incidents.findForLinkedGuardian(guardian.getUid(), student.getUid())
                .stream().map(IncidentRecord::getId).toList());
        assertTrue(incidents.findForLinkedGuardian("other-guardian", student.getUid()).isEmpty());

        Instant firstRead = notice.getSentAt().plusSeconds(15).truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        assertEquals(0, notices.reply(notice.getId(), "other-guardian", "Respuesta", firstRead));
        assertEquals(1, notices.reply(notice.getId(), guardian.getUid(), "Respuesta", firstRead));
        assertEquals(0, notices.reply(
                notice.getId(), guardian.getUid(), "Respuesta repetida", firstRead.plusSeconds(60)
        ));
        var replied = notices.findForGuardian(guardian.getUid(), PageRequest.ofSize(10))
                .getContent().getFirst();
        assertEquals(firstRead, replied.getReadAt());
        assertEquals(firstRead, replied.getRepliedAt());
        assertEquals("Respuesta", replied.getGuardianReply());

        links.deleteById(link.getId());
        links.flush();
        assertTrue(incidents.findForLinkedGuardian(guardian.getUid(), student.getUid()).isEmpty());
        assertTrue(notices.findForGuardian(guardian.getUid(), PageRequest.ofSize(10)).isEmpty());
    }

    @Test
    void pendingJustificationStoresEvidenceAndGradeMetricsOmitIndividualTasks() {
        var attendance = attendanceRecords.save(new AttendanceRecord(
                assignment, student, SESSION_DATE, AttendanceRecord.Status.FALTA
        ));
        var evidence = new StoredAcademicFile("evidencia.pdf", "application/pdf", FILE);
        var justification = justifications.save(new AbsenceJustification(attendance, link, evidence));
        assertNotNull(justification.getSubmittedAt());
        assertNull(justification.getApprovedAt());

        var present = new AttendanceRecord(assignment, student, SESSION_DATE.plusDays(1), AttendanceRecord.Status.PRESENTE);
        assertThrows(IllegalArgumentException.class, () -> new AbsenceJustification(present, link, evidence));
        entityManager.flush();
        entityManager.clear();
        assertArrayEquals(FILE, justifications.findByAttendance_Id(attendance.getId())
                .orElseThrow().getEvidence().getContent());
        assertEquals(justification.getId(), justifications.pendingForTeacher(teacher.getUid()).getFirst().getId());
        assertEquals(AttendanceRecord.Status.FALTA, attendanceRecords.totalsForStudent(student.getUid()).getFirst().getStatus());

        var firstTask = tasks.save(new AcademicTask(assignment, "Trabajo revisado", "", SESSION_DATE));
        var first = new TaskSubmission(firstTask, student, "", Instant.now(), TaskSubmission.Status.ENTREGADA);
        first.grade(0, "Revisar");
        submissions.save(first);
        var secondTask = tasks.save(new AcademicTask(assignment, "Trabajo pendiente", "", SESSION_DATE));
        submissions.save(new TaskSubmission(secondTask, student, "", Instant.now(), TaskSubmission.Status.ENTREGADA));
        var totals = submissions.gradeTotalsForStudent(student.getUid());

        assertEquals(0.0, totals.getAverageGrade());
        assertEquals(1, totals.getGradedCount());
        assertEquals(2, totals.getSubmittedCount());
        assertNull(submissions.gradeTotalsForStudent("no-submissions").getAverageGrade());
    }

    @Test
    void preventsMultipleAttendanceRecordsForTheSameAssignmentStudentAndDate() {
        attendanceRecords.saveAndFlush(new AttendanceRecord(assignment, student, SESSION_DATE, AttendanceRecord.Status.FALTA));
        assertThrows(DataIntegrityViolationException.class, () -> attendanceRecords.saveAndFlush(
                new AttendanceRecord(assignment, student, SESSION_DATE, AttendanceRecord.Status.PRESENTE)
        ));
    }

    @Test
    void auditEntryRequiresReasonAndSavesRoleSnapshot() {
        assertThrows(IllegalArgumentException.class, () -> new AuditLog(
                teacher.getUid(), teacher.getRole(), AuditLog.Action.EDITAR, AuditLog.EntityType.TASK_SUBMISSION, 57L, "  "
        ));
        var audit = audits.save(new AuditLog(
                teacher.getUid(), teacher.getRole(), AuditLog.Action.EDITAR,
                AuditLog.EntityType.TASK_SUBMISSION, 57L, "  Corrección de registro  "
        ));

        var saved = audits.findByEntityTypeAndEntityIdOrderByRecordedAtDescIdDesc(
                AuditLog.EntityType.TASK_SUBMISSION, 57L, PageRequest.ofSize(10)
        ).getContent().getFirst();
        assertEquals(audit.getId(), saved.getId());
        assertEquals("Corrección de registro", saved.getReason());
        assertEquals(AccountRole.DOCENTE, saved.getActorRole());
    }
}
