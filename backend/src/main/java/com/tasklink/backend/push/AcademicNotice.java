package com.tasklink.backend.push;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "tasklink_notice")
class AcademicNotice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_uid", nullable = false, length = 128)
    private String recipientUid;

    @Column(name = "recipient_role", nullable = false, length = 16)
    private String recipientRole;

    @Column(name = "student_uid", length = 128)
    private String studentUid;

    @Column(nullable = false, length = 32)
    private String kind;

    @Column(nullable = false, length = 80)
    private String title;

    @Column(nullable = false, length = 256)
    private String message;

    @Column(name = "created_at", nullable = false)
    @ColumnDefault("current_timestamp")
    private OffsetDateTime createdAt;

    @Column(name = "next_attempt_at", nullable = false)
    @ColumnDefault("current_timestamp")
    private OffsetDateTime nextAttemptAt;

    @Column(nullable = false)
    @ColumnDefault("0")
    private int attempts;

    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean delivered;

    protected AcademicNotice() {}
}
