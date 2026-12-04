package com.tasklink.backend.academic;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskSubmissionAttachmentRepository
        extends JpaRepository<TaskSubmissionAttachment, Long> {

    @Query("""
            select attachment.fileName
            from TaskSubmissionAttachment attachment
            where attachment.id = :submissionId
            """)
    Optional<String> findFileNameBySubmissionId(@Param("submissionId") Long submissionId);
}