package com.tasklink.backend.academic;

import com.tasklink.backend.account.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "task_submissions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_task_submission_task_student",
                columnNames = {"task_id", "student_uid"}
        )
)
public class TaskSubmission {

    public enum Status {
        ENTREGADA,
        ENTREGADA_TARDE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private AcademicTask task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_uid", nullable = false)
    private UserAccount student;

    @Lob
    @Column(nullable = false)
    private String comment;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    private Integer grade;

    @Column(length = 1000)
    private String feedback;

    protected TaskSubmission() {
    }

    TaskSubmission(
            AcademicTask task, UserAccount student, String comment,
            Instant submittedAt, Status status
    ) {
        this.task = task;
        this.student = student;
        this.comment = comment;
        this.submittedAt = submittedAt;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public String getComment() {
        return comment;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Status getStatus() {
        return status;
    }

    UserAccount getStudent() { return student; }

    public Long getTaskId() {
        return task.getId();
    }

    public Integer getGrade() {
        return grade;
    }

    public String getFeedback() {
        return feedback;
    }

    void grade(int grade, String feedback) {
        this.grade = grade;
        this.feedback = feedback;
    }

    void clearGrade() {
        grade = null;
        feedback = null;
    }
}
