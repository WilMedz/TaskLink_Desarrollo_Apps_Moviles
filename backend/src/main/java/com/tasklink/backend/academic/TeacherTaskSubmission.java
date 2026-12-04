package com.tasklink.backend.academic;

import java.time.Instant;

public record TeacherTaskSubmission(
        Long id,
        String studentName,
        String comment,
        Instant submittedAt,
        TaskSubmission.Status status,
        String attachmentName,
        Integer grade,
        String feedback
) {}
