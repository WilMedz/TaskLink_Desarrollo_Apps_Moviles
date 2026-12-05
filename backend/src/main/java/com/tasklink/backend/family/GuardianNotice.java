package com.tasklink.backend.family;

import com.tasklink.backend.academic.TeachingAssignment;
import com.tasklink.backend.account.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "guardian_notices", indexes = @Index(
        name = "idx_guardian_notices_recipient", columnList = "guardian_uid,id"
))
public class GuardianNotice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teaching_assignment_id", nullable = false)
    private TeachingAssignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_uid", nullable = false)
    private UserAccount student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guardian_uid", nullable = false)
    private UserAccount guardian;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(name = "sent_at", nullable = false, updatable = false)
    private Instant sentAt;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "guardian_reply", length = 2000)
    private String guardianReply;

    @Column(name = "replied_at")
    private Instant repliedAt;

    protected GuardianNotice() {}

    public GuardianNotice(TeachingAssignment assignment, GuardianStudentLink link, String message) {
        String normalized = message == null ? "" : message.strip();
        if (normalized.isEmpty() || normalized.length() > 2000) {
            throw new IllegalArgumentException("El aviso debe tener entre 1 y 2000 caracteres.");
        }
        this.assignment = Objects.requireNonNull(assignment);
        this.student = Objects.requireNonNull(link).getStudent();
        this.guardian = link.getGuardian();
        this.message = normalized;
        this.sentAt = Instant.now();
    }

    public Long getId() { return id; }
    public TeachingAssignment getAssignment() { return assignment; }
    public UserAccount getStudent() { return student; }
    public UserAccount getGuardian() { return guardian; }
    public String getMessage() { return message; }
    public Instant getSentAt() { return sentAt; }
    public Instant getReadAt() { return readAt; }
    public String getGuardianReply() { return guardianReply; }
    public Instant getRepliedAt() { return repliedAt; }
}
