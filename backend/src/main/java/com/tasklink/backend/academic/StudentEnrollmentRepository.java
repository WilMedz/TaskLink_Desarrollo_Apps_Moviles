package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentEnrollmentRepository
        extends JpaRepository<StudentEnrollment, Long> {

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
