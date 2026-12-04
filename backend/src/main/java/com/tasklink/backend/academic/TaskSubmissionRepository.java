package com.tasklink.backend.academic;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface TaskSubmissionRepository extends JpaRepository<TaskSubmission, Long> {

    Optional<TaskSubmission> findByTask_IdAndStudent_Uid(Long taskId, String studentUid);

    List<TaskSubmission> findAllByStudent_Uid(String studentUid);

    @Query("""
        select attachment.fileName
        from TaskSubmissionAttachment attachment
        where attachment.id = :submissionId
        """)
    Optional<String> findFileNameBySubmissionId(@Param("submissionId") Long submissionId);
}