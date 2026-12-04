package com.tasklink.backend.academic;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AcademicTaskRepository extends JpaRepository<AcademicTask, Long> {

    boolean existsByAssignmentAndTitle(TeachingAssignment assignment, String title);

    long countByStatus(AcademicTask.Status status);

    long countByAssignment_IdAndStatus(long assignmentId, AcademicTask.Status status);

    @Query("""
            select count(task) from AcademicTask task
            where task.status = :status and exists (
                select 1 from StudentEnrollment enrollment
                where enrollment.student.uid = :studentUid and enrollment.section = task.assignment.section
            )
            """)
    long countForEnrolledStudent(String studentUid, AcademicTask.Status status);

    boolean existsByIdAndStatusAndAssignment_Teacher_Uid(
            Long taskId, AcademicTask.Status status, String teacherUid
    );

    List<AcademicTask> findByAssignment_IdAndStatusOrderByDueDateDescIdDesc(
            Long assignmentId, AcademicTask.Status status
    );

    @Query("""
            select task
            from AcademicTask task
            join fetch task.assignment assignment
            join fetch assignment.course
            join fetch assignment.section section
            where task.status = :status
              and exists (
                  select enrollment.id
                  from StudentEnrollment enrollment
                  where enrollment.student.uid = :studentUid
                    and enrollment.section.id = section.id
              )
            order by task.dueDate asc, task.id asc
            """)
    List<AcademicTask> findForStudent(
            @Param("studentUid") String studentUid,
            @Param("status") AcademicTask.Status status
    );
}
