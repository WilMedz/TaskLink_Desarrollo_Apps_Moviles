package com.tasklink.backend.family;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "guardian_student_links", uniqueConstraints = @UniqueConstraint(
        name = "uk_guardian_student_link", columnNames = {"guardian_uid", "student_uid"}
))
public class GuardianStudentLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guardian_uid", nullable = false)
    private UserAccount guardian;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_uid", nullable = false)
    private UserAccount student;

    @Column(name = "linked_at", nullable = false, updatable = false)
    private Instant linkedAt;

    protected GuardianStudentLink() {}

    public GuardianStudentLink(UserAccount guardian, UserAccount student) {
        if (guardian == null || guardian.getRole() != AccountRole.TUTOR
                || student == null || student.getRole() != AccountRole.ESTUDIANTE) {
            throw new IllegalArgumentException("El vínculo requiere una cuenta de tutor y una de estudiante.");
        }

        this.guardian = guardian;
        this.student = student;
        this.linkedAt = Instant.now();
    }

    public Long getId() { return id; }
    public UserAccount getGuardian() { return guardian; }
    public UserAccount getStudent() { return student; }
    public Instant getLinkedAt() { return linkedAt; }
}
