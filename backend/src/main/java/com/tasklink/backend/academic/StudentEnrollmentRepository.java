package com.tasklink.backend.academic;

import com.tasklink.backend.account.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentEnrollmentRepository
        extends JpaRepository<StudentEnrollment, Long> {

    boolean existsByStudentAndSection(UserAccount student, SchoolSection section);
}