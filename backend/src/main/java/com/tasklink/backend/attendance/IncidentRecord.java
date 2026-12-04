package com.tasklink.backend.attendance;

import com.tasklink.backend.academic.TeachingAssignment;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "incident_records", indexes = {
        @Index(name = "idx_incidents_student", columnList = "student_uid"),
        @Index(name = "idx_incidents_assignment", columnList = "teaching_assignment_id")
})
public class IncidentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teaching_assignment_id", nullable = false)
    private TeachingAssignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_uid", nullable = false)
    private UserAccount student;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "incident_date", nullable = false)
    private LocalDate date;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected IncidentRecord() {}

    public IncidentRecord(TeachingAssignment assignment, UserAccount student, String description) {
        this(assignment, student, LocalDate.now(), description);
    }

    public IncidentRecord(TeachingAssignment assignment, UserAccount student, LocalDate date, String description) {
        if (student == null || student.getRole() != AccountRole.ESTUDIANTE) {
            throw new IllegalArgumentException("La incidencia requiere una cuenta de estudiante.");
        }

        this.assignment = Objects.requireNonNull(assignment);
        this.student = student;
        change(date, description);
        this.recordedAt = Instant.now();
    }

    void change(LocalDate date, String description) {
        String summary = description == null ? "" : description.strip();
        if (summary.isEmpty() || summary.length() > 2000) {
            throw new IllegalArgumentException("La incidencia debe tener entre 1 y 2000 caracteres.");
        }

        this.date = Objects.requireNonNull(date);
        this.description = summary;
    }

    public Long getId() { return id; }
    public TeachingAssignment getAssignment() { return assignment; }
    public UserAccount getStudent() { return student; }
    public String getDescription() { return description; }
    public LocalDate getDate() { return date; }
    public Instant getRecordedAt() { return recordedAt; }
}
