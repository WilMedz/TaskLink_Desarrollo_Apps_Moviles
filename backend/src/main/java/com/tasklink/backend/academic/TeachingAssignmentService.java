package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TeachingAssignmentService {

    private final TeachingAssignmentRepository assignments;
    private final UserAccountRepository accounts;
    private final CourseRepository courses;
    private final SchoolSectionRepository sections;

    public TeachingAssignmentService(
            TeachingAssignmentRepository assignments,
            UserAccountRepository accounts,
            CourseRepository courses,
            SchoolSectionRepository sections
    ) {
        this.assignments = assignments;
        this.accounts = accounts;
        this.courses = courses;
        this.sections = sections;
    }

    @Transactional
    public TeachingAssignment create(String teacherUid, Long courseId, Long sectionId) {
        if (teacherUid == null || teacherUid.isBlank()
                || courseId == null || courseId <= 0
                || sectionId == null || sectionId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selecciona el docente, el curso y la sección."
            );
        }

        UserAccount teacher = accounts.findByUidForUpdate(teacherUid.strip())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La cuenta docente no existe."
                ));

        if (teacher.getRole() != AccountRole.DOCENTE || !teacher.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selecciona una cuenta docente activa."
            );
        }

        Course course = courses.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El curso no existe."
                ));

        SchoolSection section = sections.findById(sectionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La sección no existe."
                ));

        return assignments.saveAndFlush(
                new TeachingAssignment(teacher, course, section)
        );
    }

    @Transactional(readOnly = true)
    public List<TeachingAssignment> listForAdmin() {
        return assignments.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<TeachingAssignment> listForTeacher(Jwt jwt) {
        boolean verified = Boolean.TRUE.equals(
                jwt.getClaimAsBoolean("email_verified")
        );

        boolean activeTeacher = accounts.findById(jwt.getSubject())
                .map(account -> account.isActive()
                        && account.getRole() == AccountRole.DOCENTE)
                .orElse(false);

        if (!verified || !activeTeacher) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La consulta requiere una cuenta docente activa y verificada."
            );
        }

        return assignments.findForTeacher(jwt.getSubject());
    }

    @Transactional(readOnly = true)
    public List<TeachingAssignment> listForStudent(Jwt jwt) {
        String studentUid = jwt.getSubject();
        boolean verified = Boolean.TRUE.equals(
                jwt.getClaimAsBoolean("email_verified")
        );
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

        return assignments.findForStudent(studentUid);
    }
}