package com.tasklink.backend.attendance;

import com.tasklink.backend.push.AcademicNotifications;
import com.tasklink.backend.academic.files.StoredAcademicFile;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.api.ApiPage;
import com.tasklink.backend.audit.AuditLog;
import com.tasklink.backend.audit.AuditTrail;
import com.tasklink.backend.security.AcademicAccess;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AttendanceService {

    private final AttendanceRecordRepository records;
    private final AbsenceJustificationRepository justifications;
    private final AcademicAccess access;
    private final AuditTrail audit;
    private final AcademicNotifications notifications;

    public AttendanceService(
            AttendanceRecordRepository records, AbsenceJustificationRepository justifications,
            AcademicAccess access, AuditTrail audit, AcademicNotifications notifications
    ) {
        this.records = records;
        this.justifications = justifications;
        this.access = access;
        this.audit = audit;
        this.notifications = notifications;
    }

    @Transactional
    public Entry register(
            Jwt jwt, long assignmentId, String studentUid, LocalDate date, AttendanceRecord.Status status
    ) {
        var assignment = access.ownedAssignment(jwt, assignmentId);
        var student = access.enrolledStudent(assignment, studentUid);
        requireManualStatus(status);
        try {
            return entry(records.saveAndFlush(new AttendanceRecord(assignment, student, date, status)));
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya hay una asistencia para ese estudiante y fecha.", error);
        }
    }

    @Transactional(readOnly = true)
    public List<Entry> listForTeacher(Jwt jwt, long assignmentId, LocalDate date) {
        access.ownedAssignment(jwt, assignmentId);
        return records.findByAssignment_IdAndDateOrderByIdAsc(assignmentId, date).stream()
                .map(AttendanceService::entry).toList();
    }

    @Transactional(readOnly = true)
    public ApiPage<Entry> listForStudent(Jwt jwt, List<AttendanceRecord.Status> status, int page, int size) {
        access.requireRole(jwt, AccountRole.ESTUDIANTE);
        return listForUid(jwt.getSubject(), status, page, size);
    }

    @Transactional(readOnly = true)
    public ApiPage<Entry> listForGuardian(Jwt jwt, String studentUid, List<AttendanceRecord.Status> status, int page, int size) {
        access.linkedStudent(jwt, studentUid);
        return listForUid(studentUid, status, page, size);
    }

    @Transactional
    public Entry edit(Jwt jwt, long assignmentId, long id, AttendanceRecord.Status status, String reason) {
        var actor = access.requireRole(jwt, AccountRole.DOCENTE);
        access.ownedAssignment(actor, assignmentId);
        var attendance = attendance(assignmentId, id);
        requireManualStatus(status);
        AuditTrail.requireReason(reason);
        if (attendance.getStatus() != status) {
            audit.record(actor, AuditLog.Action.EDITAR, AuditLog.EntityType.ATTENDANCE_RECORD, id, reason);
            attendance.changeStatus(status);
        }
        return entry(attendance);
    }

    @Transactional
    public void delete(Jwt jwt, long assignmentId, long id, String reason) {
        var actor = access.requireRole(jwt, AccountRole.DOCENTE);
        access.ownedAssignment(actor, assignmentId);
        var attendance = attendance(assignmentId, id);
        audit.record(actor, AuditLog.Action.ELIMINAR, AuditLog.EntityType.ATTENDANCE_RECORD, id, reason);
        justifications.findByAttendance_Id(id).ifPresent(justifications::delete);
        records.delete(attendance);
    }

    @Transactional
    public Justification submitEvidence(Jwt jwt, long attendanceId, StoredAcademicFile evidence) {
        access.requireRole(jwt, AccountRole.TUTOR);
        var attendance = records.lockForGuardian(attendanceId, jwt.getSubject())
                .orElseThrow(AttendanceService::attendanceNotFound);
        var link = access.linkedStudent(jwt, attendance.getStudent().getUid());
        if (attendance.getStatus() != AttendanceRecord.Status.FALTA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La asistencia debe estar registrada como falta.");
        }
        if (justifications.findByAttendance_Id(attendanceId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya hay evidencia registrada para esta falta.");
        }
        var saved = justifications.save(new AbsenceJustification(attendance, link, evidence));
        notifications.evidenceUploaded(attendance.getAssignment().getTeacher());
        return justification(saved);
    }

    @Transactional(readOnly = true)
    public List<PendingJustification> pending(Jwt jwt, long assignmentId) {
        access.ownedAssignment(jwt, assignmentId);
        return justifications.pendingForAssignment(assignmentId, AttendanceRecord.Status.FALTA).stream()
                .map(row -> new PendingJustification(row.getId(), row.getAttendanceId(), row.getFileName(), row.getSubmittedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public StoredAcademicFile evidence(Jwt jwt, long assignmentId, long attendanceId) {
        access.ownedAssignment(jwt, assignmentId);
        return findJustification(assignmentId, attendanceId).getEvidence();
    }

    @Transactional
    public Justification approve(Jwt jwt, long assignmentId, long attendanceId, String reason) {
        var actor = access.requireRole(jwt, AccountRole.DOCENTE);
        access.ownedAssignment(actor, assignmentId);
        var attendance = attendance(assignmentId, attendanceId);
        var justification = findJustification(assignmentId, attendanceId);
        AuditTrail.requireReason(reason);
        if (attendance.getStatus() == AttendanceRecord.Status.JUSTIFICADA && justification.getApprovedAt() != null) {
            return justification(justification);
        }
        if (attendance.getStatus() != AttendanceRecord.Status.FALTA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La asistencia debe estar registrada como falta.");
        }
        audit.record(actor, AuditLog.Action.EDITAR, AuditLog.EntityType.ATTENDANCE_RECORD, attendanceId, reason);
        justification.approve(actor);
        return justification(justification);
    }

    private ApiPage<Entry> listForUid(String uid, List<AttendanceRecord.Status> status, int page, int size) {
        var request = ApiPage.request(page, size);
        var result = status == null || status.isEmpty()
                ? records.findByStudent_UidOrderByDateDescIdDesc(uid, request)
                : records.findByStudent_UidAndStatusInOrderByDateDescIdDesc(uid, status, request);
        return ApiPage.from(result
                .map(AttendanceService::entry));
    }

    private AttendanceRecord attendance(long assignmentId, long id) {
        return records.findByIdAndAssignment_Id(id, assignmentId).orElseThrow(AttendanceService::attendanceNotFound);
    }

    private AbsenceJustification findJustification(long assignmentId, long id) {
        return justifications.findByAttendance_IdAndAttendance_Assignment_Id(id, assignmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La justificación no está disponible."));
    }

    private static void requireManualStatus(AttendanceRecord.Status status) {
        if (status == AttendanceRecord.Status.JUSTIFICADA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La asistencia cambia a JUSTIFICADA al aprobar la evidencia.");
        }
    }

    private static ResponseStatusException attendanceNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "La asistencia no está disponible.");
    }

    private static Entry entry(AttendanceRecord attendance) {
        var assignment = attendance.getAssignment();
        return new Entry(
                attendance.getId(), assignment.getId(), assignment.getCourse().getName(), assignment.getSection().getPeriod(),
                attendance.getStudent().getUid(), attendance.getDate(), attendance.getStatus()
        );
    }

    private static Justification justification(AbsenceJustification justification) {
        var attendance = justification.getAttendance();
        return new Justification(
                justification.getId(), attendance.getId(), attendance.getStatus(), justification.getEvidence().getFileName(),
                justification.getSubmittedAt(), justification.getApprovedAt()
        );
    }

    public record Entry(
            long id, long assignmentId, String courseName, String period, String studentUid,
            LocalDate date, AttendanceRecord.Status status
    ) {}

    public record Justification(
            long id, long attendanceId, AttendanceRecord.Status status, String fileName, Instant submittedAt, Instant approvedAt
    ) {}

    public record PendingJustification(long id, long attendanceId, String fileName, Instant submittedAt) {}
}
