package com.tasklink.backend.attendance;

import com.tasklink.backend.academic.TeachingAssignment;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.Objects;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "attendance_records", uniqueConstraints = @UniqueConstraint(
        name = "uk_attendance_assignment_student_date",
        columnNames = {"teaching_assignment_id", "student_uid", "attendance_date"}
), indexes = @Index(name = "idx_attendance_student_status", columnList = "student_uid,status"))
public class AttendanceRecord {

    public enum Status { PRESENTE, TARDANZA, FALTA, JUSTIFICADA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teaching_assignment_id", nullable = false)
    private TeachingAssignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_uid", nullable = false)
    private UserAccount student;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private Status status;

    protected AttendanceRecord() {}

    public AttendanceRecord(TeachingAssignment assignment, UserAccount student, LocalDate date, Status status) {
        if (student == null || student.getRole() != AccountRole.ESTUDIANTE) {
            throw new IllegalArgumentException("La asistencia requiere una cuenta de estudiante.");
        }
        this.assignment = Objects.requireNonNull(assignment);
        this.student = student;
        this.date = Objects.requireNonNull(date);
        this.status = Objects.requireNonNull(status);
    }

    public Long getId() { return id; }
    public TeachingAssignment getAssignment() { return assignment; }
    public UserAccount getStudent() { return student; }
    public LocalDate getDate() { return date; }
    public Status getStatus() { return status; }

    void changeStatus(Status status) {
        this.status = Objects.requireNonNull(status);
    }
}
