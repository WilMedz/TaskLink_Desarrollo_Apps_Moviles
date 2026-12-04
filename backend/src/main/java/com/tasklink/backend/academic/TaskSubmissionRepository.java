package com.tasklink.backend.academic;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface TaskSubmissionRepository extends JpaRepository<TaskSubmission, Long> {

    Optional<TaskSubmission> findByTask_IdAndStudent_Uid(Long taskId, String studentUid);

    List<TaskSubmission> findAllByStudent_Uid(String studentUid);

    @Query("""
            select new com.tasklink.backend.academic.TeacherTaskSubmission(
                submission.id, coalesce(student.displayName, student.uid), submission.comment,
                submission.submittedAt, submission.status, attachment.fileName,
                submission.grade, submission.feedback
            )
            from TaskSubmission submission
            join submission.student student
            left join TaskSubmissionAttachment attachment on attachment.id = submission.id
            where submission.task.id = :taskId
            order by submission.submittedAt desc, submission.id desc
            """)
    List<TeacherTaskSubmission> findForReview(@Param("taskId") long taskId);

    boolean existsByIdAndTask_Id(Long id, Long taskId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TaskSubmission> findByIdAndTask_Id(Long id, Long taskId);

    @Query("""
        select attachment.fileName
        from TaskSubmissionAttachment attachment
        where attachment.id = :submissionId
        """)
    Optional<String> findFileNameBySubmissionId(@Param("submissionId") Long submissionId);
}
