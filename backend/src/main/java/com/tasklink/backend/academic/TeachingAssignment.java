package com.tasklink.backend.academic;

import com.tasklink.backend.account.UserAccount;
import jakarta.persistence.*;

@Entity
@Table(
        name = "teaching_assignments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_teaching_assignment_teacher_course_section",
                columnNames = {"teacher_uid", "course_id", "section_id"}
        )
)
public class TeachingAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_uid", nullable = false)
    private UserAccount teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    private SchoolSection section;

    protected TeachingAssignment() {
    }

    TeachingAssignment(UserAccount teacher, Course course, SchoolSection section) {
        this.teacher = teacher;
        this.course = course;
        this.section = section;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getTeacher() {
        return teacher;
    }

    public Course getCourse() {
        return course;
    }

    public SchoolSection getSection() {
        return section;
    }
}