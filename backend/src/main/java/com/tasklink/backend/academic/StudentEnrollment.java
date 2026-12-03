package com.tasklink.backend.academic;

import com.tasklink.backend.account.UserAccount;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "student_enrollments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_student_enrollment_student_section",
                columnNames = {"student_uid", "section_id"}
        )
)
public class StudentEnrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_uid", nullable = false)
    private UserAccount student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    private SchoolSection section;

    protected StudentEnrollment() {
    }

    public StudentEnrollment(UserAccount student, SchoolSection section) {
        this.student = student;
        this.section = section;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getStudent() {
        return student;
    }

    public SchoolSection getSection() {
        return section;
    }
}