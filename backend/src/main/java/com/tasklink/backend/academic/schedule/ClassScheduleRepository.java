package com.tasklink.backend.academic.schedule;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClassScheduleRepository extends JpaRepository<ClassSchedule, Long> {

    List<ClassSchedule> findByAssignment_Id(long assignmentId);

    Optional<ClassSchedule> findByIdAndAssignment_Id(long id, long assignmentId);

    @EntityGraph(attributePaths = {"assignment.course", "assignment.section"})
    List<ClassSchedule> findByAssignment_Teacher_Uid(String teacherUid);

    @EntityGraph(attributePaths = {"assignment.course", "assignment.section"})
    @Query("""
            select schedule from ClassSchedule schedule
            where exists (
                select 1 from StudentEnrollment enrollment
                where enrollment.student.uid = :studentUid
                  and enrollment.section = schedule.assignment.section
            )
            """)
    List<ClassSchedule> findForEnrolledStudent(String studentUid);
}
