package com.tasklink.backend.academic;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentEnrollmentRepository
        extends JpaRepository<StudentEnrollment, Long> {

    @EntityGraph(attributePaths = {"student", "section"})
    Page<StudentEnrollment> findAllByOrderByIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = "student")
    List<StudentEnrollment> findBySection_IdAndStudent_RoleAndStudent_ActiveTrueOrderByIdAsc(
            long sectionId, AccountRole role
    );

    boolean existsByStudentAndSection(UserAccount student, SchoolSection section);

    long countBySection_IdAndStudent_RoleAndStudent_ActiveTrue(long sectionId, AccountRole role);

    @Query("""
        select section
        from StudentEnrollment enrollment
        join enrollment.section section
        where enrollment.student.uid = :studentUid
        order by section.schoolYear desc, section.id
        """)
    List<SchoolSection> findSectionsByStudentUid(@Param("studentUid") String studentUid);
}
