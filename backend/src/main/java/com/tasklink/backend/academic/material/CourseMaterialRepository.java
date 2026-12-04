package com.tasklink.backend.academic.material;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CourseMaterialRepository extends JpaRepository<CourseMaterial, Long> {

    Optional<CourseMaterial> findByIdAndAssignment_Teacher_Uid(long id, String teacherUid);

    Optional<CourseMaterial> findByIdAndAssignment_Id(long id, long assignmentId);

    @Query("""
            select material.id as id, material.title as title, material.assignment.id as assignmentId,
                   material.file.fileName as fileName, material.publishedAt as publishedAt
            from CourseMaterial material where material.assignment.id = :assignmentId
            order by material.publishedAt desc, material.id desc
            """)
    List<MaterialSummary> summariesForAssignment(long assignmentId);

    long countByAssignment_Id(long assignmentId);

    @Query("""
            select material.id as id, material.title as title, material.assignment.id as assignmentId,
                   material.file.fileName as fileName, material.publishedAt as publishedAt
            from CourseMaterial material
            where exists (
                select 1 from StudentEnrollment enrollment
                where enrollment.student.uid = :studentUid
                  and enrollment.section = material.assignment.section
            )
            order by material.publishedAt desc, material.id desc
            """)
    List<MaterialSummary> summariesForEnrolledStudent(String studentUid);

    @Query("""
            select material from CourseMaterial material
            where material.id = :id and exists (
                select 1 from StudentEnrollment enrollment
                where enrollment.student.uid = :studentUid
                  and enrollment.section = material.assignment.section
            )
            """)
    Optional<CourseMaterial> findForEnrolledStudent(long id, String studentUid);

    interface MaterialSummary {
        Long getId();
        String getTitle();
        Long getAssignmentId();
        String getFileName();
        Instant getPublishedAt();
    }
}
