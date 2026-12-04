package com.tasklink.backend.attendance;

import com.tasklink.backend.academic.files.StoredAcademicFile;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.family.GuardianStudentLink;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "absence_justifications", uniqueConstraints = @UniqueConstraint(
        name = "uk_justification_attendance", columnNames = "attendance_id"
))
public class AbsenceJustification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attendance_id", nullable = false)
    private AttendanceRecord attendance;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guardian_uid", nullable = false)
    private UserAccount guardian;

    @Embedded
    private StoredAcademicFile evidence;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_uid")
    private UserAccount approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    protected AbsenceJustification() {}

    public AbsenceJustification(AttendanceRecord attendance, GuardianStudentLink link, StoredAcademicFile evidence) {
        if (attendance == null || attendance.getStatus() != AttendanceRecord.Status.FALTA) {
            throw new IllegalArgumentException("Solo se puede justificar una falta.");
        }
        if (link == null || !attendance.getStudent().getUid().equals(link.getStudent().getUid())) {
            throw new IllegalArgumentException("El tutor debe estar vinculado con el estudiante de la falta.");
        }

        this.attendance = attendance;
        this.guardian = link.getGuardian();
        this.evidence = Objects.requireNonNull(evidence);
        this.submittedAt = Instant.now();
    }

    public Long getId() { return id; }
    public AttendanceRecord getAttendance() { return attendance; }
    public UserAccount getGuardian() { return guardian; }
    public StoredAcademicFile getEvidence() { return evidence; }
    public Instant getSubmittedAt() { return submittedAt; }
    public UserAccount getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }

    void approve(UserAccount teacher) {
        attendance.changeStatus(AttendanceRecord.Status.JUSTIFICADA);
        approvedBy = teacher;
        approvedAt = Instant.now();
    }
}
