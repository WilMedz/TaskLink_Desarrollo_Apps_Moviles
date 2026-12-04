package com.tasklink.backend.attendance;

import com.tasklink.backend.push.AcademicNotifications;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.api.ApiPage;
import com.tasklink.backend.audit.AuditLog;
import com.tasklink.backend.audit.AuditTrail;
import com.tasklink.backend.security.AcademicAccess;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IncidentService {

    private final IncidentRecordRepository incidents;
    private final AcademicAccess access;
    private final AuditTrail audit;
    private final AcademicNotifications notifications;

    public IncidentService(IncidentRecordRepository incidents, AcademicAccess access, AuditTrail audit,
                           AcademicNotifications notifications) {
        this.incidents = incidents;
        this.access = access;
        this.audit = audit;
        this.notifications = notifications;
    }

    @Transactional
    public Entry register(Jwt jwt, long assignmentId, String studentUid, LocalDate date, String description) {
        var assignment = access.ownedAssignment(jwt, assignmentId);
        var student = access.enrolledStudent(assignment, studentUid);
        var incident = incidents.save(new IncidentRecord(assignment, student, date, description));
        notifications.incident(student);
        return entry(incident);
    }

    @Transactional(readOnly = true)
    public List<Entry> listForTeacher(Jwt jwt, long assignmentId, LocalDate date) {
        access.ownedAssignment(jwt, assignmentId);
        return incidents.findByAssignment_IdAndDateOrderByRecordedAtDescIdDesc(assignmentId, date)
                .stream().map(IncidentService::entry).toList();
    }

    @Transactional(readOnly = true)
    public List<Entry> listForGuardian(Jwt jwt, String studentUid) {
        access.linkedStudent(jwt, studentUid);
        return incidents.findForLinkedGuardian(jwt.getSubject(), studentUid).stream().map(IncidentService::entry).toList();
    }

    @Transactional(readOnly = true)
    public ApiPage<Entry> listForAdmin(Jwt jwt, int page, int size) {
        access.requireRole(jwt, AccountRole.ADMIN);
        return ApiPage.from(incidents.findAllByOrderByRecordedAtDescIdDesc(ApiPage.request(page, size)).map(IncidentService::entry));
    }

    @Transactional
    public Entry edit(Jwt jwt, long assignmentId, long id, LocalDate date, String description, String reason) {
        var actor = access.requireRole(jwt, AccountRole.DOCENTE);
        access.ownedAssignment(actor, assignmentId);
        var incident = incident(assignmentId, id);
        AuditTrail.requireReason(reason);
        if (!incident.getDate().equals(date) || !incident.getDescription().equals(description.strip())) {
            audit.record(actor, AuditLog.Action.EDITAR, AuditLog.EntityType.INCIDENT_RECORD, id, reason);
            incident.change(date, description);
        }
        return entry(incident);
    }

    @Transactional
    public void delete(Jwt jwt, long assignmentId, long id, String reason) {
        var actor = access.requireRole(jwt, AccountRole.DOCENTE);
        access.ownedAssignment(actor, assignmentId);
        var incident = incident(assignmentId, id);
        audit.record(actor, AuditLog.Action.ELIMINAR, AuditLog.EntityType.INCIDENT_RECORD, id, reason);
        incidents.delete(incident);
    }

    private IncidentRecord incident(long assignmentId, long id) {
        return incidents.findByIdAndAssignment_Id(id, assignmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La incidencia no está disponible."));
    }

    private static Entry entry(IncidentRecord incident) {
        return new Entry(
                incident.getId(), incident.getAssignment().getId(), incident.getStudent().getUid(),
                incident.getDate(), incident.getDescription(), incident.getRecordedAt()
        );
    }

    public record Entry(long id, long assignmentId, String studentUid, LocalDate date, String description, Instant recordedAt) {}
}
