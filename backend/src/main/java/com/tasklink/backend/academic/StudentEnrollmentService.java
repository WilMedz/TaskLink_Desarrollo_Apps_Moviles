package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StudentEnrollmentService {

    private final StudentEnrollmentRepository enrollments;
    private final UserAccountRepository accounts;
    private final SchoolSectionRepository sections;

    public StudentEnrollmentService(
            StudentEnrollmentRepository enrollments,
            UserAccountRepository accounts,
            SchoolSectionRepository sections
    ) {
        this.enrollments = enrollments;
        this.accounts = accounts;
        this.sections = sections;
    }

    @Transactional
    public StudentEnrollment create(String studentUid, Long sectionId) {
        if (studentUid == null || studentUid.isBlank()
                || sectionId == null || sectionId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecciona el estudiante y la sección."
            );
        }

        UserAccount student = accounts.findByUidForUpdate(studentUid.strip())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La cuenta del estudiante no existe."
                ));

        if (student.getRole() != AccountRole.ESTUDIANTE || !student.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecciona una cuenta de estudiante activa."
            );
        }

        SchoolSection section = sections.findById(sectionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La sección no existe."
                ));

        if (enrollments.existsByStudentAndSection(student, section)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El estudiante ya está matriculado en esta sección."
            );
        }

        return enrollments.saveAndFlush(new StudentEnrollment(student, section));
    }
}