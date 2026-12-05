
package com.tasklink.backend.academic;

import com.tasklink.backend.account.UserAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TeachingAssignmentRepository
        extends JpaRepository<TeachingAssignment, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select assignment
        from TeachingAssignment assignment
        where assignment.id = :id
        """)
    Optional<TeachingAssignment> findByIdForScheduleUpdate(
            @Param("id") long id
    );

    @Query("""
        select assignment
        from TeachingAssignment assignment
        join fetch assignment.course course
        join fetch assignment.section section
        join fetch assignment.teacher teacher
        order by section.schoolYear desc,
                 section.gradeKey,
                 section.nameKey,
                 course.nameKey,
                 assignment.id
        """)
    List<TeachingAssignment> findAllForAdmin();

    @Query("""
        select assignment
        from TeachingAssignment assignment
        join fetch assignment.course course
        join fetch assignment.section section
        where assignment.teacher.uid = :teacherUid
        order by section.schoolYear desc,
                 section.gradeKey,
                 section.nameKey,
                 course.nameKey,
                 assignment.id
        """)
    List<TeachingAssignment> findForTeacher(
            @Param("teacherUid") String teacherUid
    );

    Optional<TeachingAssignment> findByIdAndTeacher_Uid(
            Long id,
            String teacherUid
    );

    Optional<TeachingAssignment> findByTeacherAndCourseAndSection(
            UserAccount teacher,
            Course course,
            SchoolSection section
    );

    boolean existsByCourse_Id(Long courseId);

    @Query("""
    select assignment
    from TeachingAssignment assignment
    join fetch assignment.course course
    join fetch assignment.section section
    where exists (
        select enrollment.id
        from StudentEnrollment enrollment
        where enrollment.section = assignment.section
        and enrollment.student.uid = :studentUid
    )
    order by section.schoolYear desc,
             section.gradeKey,
             section.nameKey,
             course.nameKey,
             assignment.id
    """)
    List<TeachingAssignment> findForStudent(
            @Param("studentUid") String studentUid
    );
}
