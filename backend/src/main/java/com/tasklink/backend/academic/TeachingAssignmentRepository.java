package com.tasklink.backend.academic;

import com.tasklink.backend.account.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface TeachingAssignmentRepository
        extends JpaRepository<TeachingAssignment, Long> {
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
    Optional<TeachingAssignment> findByIdAndTeacher_Uid(Long id, String teacherUid);
    Optional<TeachingAssignment> findByTeacherAndCourseAndSection(
            UserAccount teacher, Course course, SchoolSection section
    );
}
