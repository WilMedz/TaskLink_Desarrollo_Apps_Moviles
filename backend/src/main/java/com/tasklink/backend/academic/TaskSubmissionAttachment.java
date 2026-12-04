package com.tasklink.backend.academic;

import jakarta.persistence.*;

@Entity
@Table(name = "task_submission_attachments")
public class TaskSubmissionAttachment {

    @Id
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id")
    private TaskSubmission submission;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Lob
    @Column(nullable = false)
    private byte[] content;

    protected TaskSubmissionAttachment() {
    }

    TaskSubmissionAttachment(TaskSubmission submission, String fileName, byte[] content) {
        this.submission = submission;
        this.fileName = fileName;
        this.content = content;
    }

    public String getFileName() {
        return fileName;
    }

    public byte[] getContent() {
        return content;
    }
}