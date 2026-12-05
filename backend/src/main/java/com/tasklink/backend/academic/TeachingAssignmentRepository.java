package com.tasklink.backend.academic;

import com.tasklink.backend.account.UserAccount;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeachingAssignmentRepository
        extends JpaRepository<TeachingAssignment, Long> {
    @EntityGraph(attributePaths = {"teacher", "course", "section"})
    List<TeachingAssignment> findAllByOrderByIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select assignment from TeachingAssignment assignment where assignment.id = :id")
    Optional<TeachingAssignment> findByIdForScheduleUpdate(@Param("id") long id);

    @Query("""
        select assignment
        from TeachingAssignment assignment
        join fetch assignment.course course
        join fetch assignment.section section
        where assignment.teacher.uid = :teacherUid
        order by section.schoolYear desc, section.gradeKey,
                 section.nameKey, course.nameKey, assignment.id
        """)
    List<TeachingAssignment> findForTeacher(@Param("teacherUid") String teacherUid);

    @Query("""
        select assignment
        from TeachingAssignment assignment
        join fetch assignment.course course
        join fetch assignment.section section
        where exists (
            select enrollment.id
            from StudentEnrollment enrollment
            where enrollment.student.uid = :studentUid
              and enrollment.section.id = section.id
        )
        order by section.schoolYear desc, section.gradeKey,
                 section.nameKey, course.nameKey, assignment.id
        """)
    List<TeachingAssignment> findForStudent(@Param("studentUid") String studentUid);

    Optional<TeachingAssignment> findByIdAndTeacher_Uid(Long id, String teacherUid);
    Optional<TeachingAssignment> findByTeacherAndCourseAndSection(
            UserAccount teacher, Course course, SchoolSection section
    );
}
