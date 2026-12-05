package com.tasklink.backend.security;

import com.tasklink.backend.academic.StudentEnrollmentRepository;
import com.tasklink.backend.academic.TeachingAssignment;
import com.tasklink.backend.academic.TeachingAssignmentRepository;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.family.GuardianStudentLink;
import com.tasklink.backend.family.GuardianStudentLinkRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class AcademicAccess {

    private final UserAccountRepository accounts;
    private final TeachingAssignmentRepository assignments;
    private final StudentEnrollmentRepository enrollments;
    private final GuardianStudentLinkRepository links;

    public AcademicAccess(
            UserAccountRepository accounts, TeachingAssignmentRepository assignments,
            StudentEnrollmentRepository enrollments, GuardianStudentLinkRepository links
    ) {
        this.accounts = accounts;
        this.assignments = assignments;
        this.enrollments = enrollments;
        this.links = links;
    }

    public UserAccount requireAccount(Jwt jwt) {
        if (!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            throw forbidden();
        }
        return accounts.findById(jwt.getSubject())
                .filter(UserAccount::isActive)
                .orElseThrow(AcademicAccess::forbidden);
    }

    public UserAccount requireRole(Jwt jwt, AccountRole role) {
        UserAccount account = requireAccount(jwt);
        if (account.getRole() != role) throw forbidden();
        return account;
    }

    public UserAccount requireAdministrator(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw forbidden();
        }
        return accounts.findById(jwt.getSubject())
                .filter(account -> account.isActive() && account.getRole() == AccountRole.ADMIN)
                .orElseThrow(AcademicAccess::forbidden);
    }

    public TeachingAssignment ownedAssignment(Jwt jwt, long assignmentId) {
        return ownedAssignment(requireRole(jwt, AccountRole.DOCENTE), assignmentId);
    }

    public TeachingAssignment ownedAssignment(UserAccount teacher, long assignmentId) {
        if (!teacher.isActive() || teacher.getRole() != AccountRole.DOCENTE) {
            throw forbidden();
        }
        return assignments.findByIdAndTeacher_Uid(assignmentId, teacher.getUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La asignación no está disponible."));
    }

    public UserAccount enrolledStudent(TeachingAssignment assignment, String studentUid) {
        return accounts.findById(studentUid)
                .filter(student -> student.isActive() && student.getRole() == AccountRole.ESTUDIANTE)
                .filter(student -> enrollments.existsByStudentAndSection(student, assignment.getSection()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El estudiante no está disponible en esta sección."));
    }

    public GuardianStudentLink linkedStudent(Jwt jwt, String studentUid) {
        UserAccount guardian = requireRole(jwt, AccountRole.TUTOR);
        return links.findByGuardian_UidAndStudent_Uid(guardian.getUid(), studentUid)
                .filter(link -> link.getStudent().isActive() && link.getStudent().getRole() == AccountRole.ESTUDIANTE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El vínculo con el estudiante no está disponible."));
    }

    private static ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "La operación requiere una cuenta activa, verificada y autorizada.");
    }
}
