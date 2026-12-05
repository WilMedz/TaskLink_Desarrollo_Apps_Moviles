package com.tasklink.backend.academic;

import java.util.List;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.security.AcademicAccess;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StudentEnrollmentService {

    private final StudentEnrollmentRepository enrollments;
    private final UserAccountRepository accounts;
    private final SchoolSectionRepository sections;
    private final AcademicAccess access;

    public StudentEnrollmentService(
            StudentEnrollmentRepository enrollments,
            UserAccountRepository accounts,
            SchoolSectionRepository sections,
            AcademicAccess access
    ) {
        this.enrollments = enrollments;
        this.accounts = accounts;
        this.sections = sections;
        this.access = access;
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

    @Transactional(readOnly = true)
    public List<SchoolSection> listSectionsForStudent(Jwt jwt) {
        String studentUid = jwt.getSubject();

        boolean verified = Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"));
        boolean activeStudent = accounts.findById(studentUid)
                .map(account -> account.isActive()
                        && account.getRole() == AccountRole.ESTUDIANTE)
                .orElse(false);

        if (!verified || !activeStudent) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La consulta requiere una cuenta de estudiante activa y verificada."
            );
        }

        return enrollments.findSectionsByStudentUid(studentUid);
    }

    @Transactional(readOnly = true)
    public List<StudentEnrollment> listForTeacherAssignment(Jwt jwt, long assignmentId) {
        var assignment = access.ownedAssignment(jwt, assignmentId);
        return enrollments.findBySection_IdAndStudent_RoleAndStudent_ActiveTrueOrderByIdAsc(
                assignment.getSection().getId(), AccountRole.ESTUDIANTE
        );
    }
}