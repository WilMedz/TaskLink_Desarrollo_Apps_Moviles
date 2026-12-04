package com.tasklink.backend.academic;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface TaskSubmissionRepository extends JpaRepository<TaskSubmission, Long> {

    Optional<TaskSubmission> findByTask_IdAndStudent_Uid(Long taskId, String studentUid);

    List<TaskSubmission> findAllByStudent_Uid(String studentUid);

    long countByGradeIsNotNull();

    @Query("""
            select avg(submission.grade) as averageGrade, count(submission.grade) as gradedCount,
                   count(submission) as submittedCount
            from TaskSubmission submission
            where submission.student.uid = :studentUid
            """)
    StudentGradeTotals gradeTotalsForStudent(@Param("studentUid") String studentUid);

    @Query("""
            select avg(submission.grade) as averageGrade, count(submission.grade) as gradedCount,
                   count(submission) as submittedCount
            from TaskSubmission submission
            where submission.task.assignment.id = :assignmentId and submission.task.status = :status
            """)
    StudentGradeTotals gradeTotalsForAssignment(long assignmentId, AcademicTask.Status status);

    @Query("""
            select count(submission) from TaskSubmission submission
            where submission.student.uid = :studentUid and submission.task.status = :status and exists (
                select 1 from StudentEnrollment enrollment
                where enrollment.student.uid = :studentUid and enrollment.section = submission.task.assignment.section
            )
            """)
    long countForEnrolledStudent(String studentUid, AcademicTask.Status status);

    @Query("""
            select submission.id as submissionId, submission.task.id as taskId, submission.task.title as title,
                   submission.task.assignment.course.name as courseName,
                   submission.task.assignment.section.period as period,
                   submission.grade as grade, submission.feedback as feedback
            from TaskSubmission submission
            where submission.student.uid = :studentUid and submission.grade is not null
            order by submission.submittedAt desc, submission.id desc
            """)
    Page<StudentGrade> gradesForStudent(String studentUid, Pageable page);

    interface StudentGrade {
        Long getSubmissionId();
        Long getTaskId();
        String getTitle();
        String getCourseName();
        String getPeriod();
        Integer getGrade();
        String getFeedback();
    }

    interface StudentGradeTotals {
        Double getAverageGrade();
        long getGradedCount();
        long getSubmittedCount();
    }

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
