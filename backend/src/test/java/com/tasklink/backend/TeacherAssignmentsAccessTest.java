package com.tasklink.backend;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.academic.Course;
import com.tasklink.backend.academic.CourseRepository;
import com.tasklink.backend.academic.SchoolSection;
import com.tasklink.backend.academic.SchoolSectionRepository;
import com.tasklink.backend.academic.StudentEnrollment;
import com.tasklink.backend.academic.StudentEnrollmentRepository;
import com.tasklink.backend.academic.TeachingAssignmentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeacherAssignmentsAccessTest {

    private static final String URL = "/api/teacher/assignments";
    private static final String DOCENTE_A = "test-mis-cursos-docente-a";
    private static final String DOCENTE_B = "test-mis-cursos-docente-b";
    private static final String SIN_ASIGNACIONES = "test-mis-cursos-vacio";
    private static final String INACTIVO = "test-mis-cursos-inactivo";
    private static final String ESTUDIANTE = "test-mis-cursos-estudiante";
    private static final String SEGUNDO_ESTUDIANTE = "test-mis-cursos-estudiante-2";
    private static final String ESTUDIANTE_INACTIVO = "test-mis-cursos-estudiante-inactivo";
    private static final String ASSIGNMENT_STUDENTS =
            "/api/teacher/teaching-assignments/{assignmentId}/students";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private SchoolSectionRepository sections;

    @Autowired
    private TeachingAssignmentService assignments;

    @Autowired
    private StudentEnrollmentRepository enrollments;

    private Long sectionBAssignmentId;

    @BeforeEach
    void prepareData() {
        accounts.saveAndFlush(new UserAccount(DOCENTE_A, AccountRole.DOCENTE));
        accounts.saveAndFlush(new UserAccount(DOCENTE_B, AccountRole.DOCENTE));
        accounts.saveAndFlush(new UserAccount(SIN_ASIGNACIONES, AccountRole.DOCENTE));
        UserAccount student = new UserAccount(ESTUDIANTE, AccountRole.ESTUDIANTE);
        student.setDisplayName("Estudiante de prueba");
        accounts.saveAndFlush(student);
        UserAccount secondStudent = new UserAccount(SEGUNDO_ESTUDIANTE, AccountRole.ESTUDIANTE);
        secondStudent.setDisplayName("Segundo estudiante de prueba");
        accounts.saveAndFlush(secondStudent);
        UserAccount inactiveStudent = new UserAccount(ESTUDIANTE_INACTIVO, AccountRole.ESTUDIANTE);
        inactiveStudent.setActive(false);
        accounts.saveAndFlush(inactiveStudent);

        UserAccount inactive = new UserAccount(INACTIVO, AccountRole.DOCENTE);
        inactive.setActive(false);
        accounts.saveAndFlush(inactive);

        Course math = courses.saveAndFlush(new Course("Matemática"));
        Course science = courses.saveAndFlush(new Course("Ciencias"));
        SchoolSection sectionA = sections.saveAndFlush(
                new SchoolSection(2026, "3.º de Secundaria", "A")
        );
        SchoolSection sectionB = sections.saveAndFlush(
                new SchoolSection(2026, "3.º de Secundaria", "B")
        );

        assignments.create(DOCENTE_A, math.getId(), sectionA.getId());
        sectionBAssignmentId = assignments.create(
                DOCENTE_B, science.getId(), sectionB.getId()
        ).getId();
        enrollments.saveAndFlush(new StudentEnrollment(student, sectionB));
        enrollments.saveAndFlush(new StudentEnrollment(secondStudent, sectionB));
        enrollments.saveAndFlush(new StudentEnrollment(inactiveStudent, sectionB));
    }

    @Test
    void eachTeacherReceivesOnlyTheirOwnAssignments() throws Exception {
        mvc.perform(get(URL).with(account(DOCENTE_A, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].courseName").value("Matemática"))
                .andExpect(jsonPath("$[0].sectionName").value("A"))
                .andExpect(jsonPath("$[0].schoolYear").value(2026));

        mvc.perform(get(URL).with(account(DOCENTE_B, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].courseName").value("Ciencias"))
                .andExpect(jsonPath("$[0].sectionName").value("B"));
    }

    @Test
    void teacherWithoutAssignmentsReceivesEmptyList() throws Exception {
        mvc.perform(get(URL).with(account(SIN_ASIGNACIONES, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void inactiveTeacherAndStudentReceive403() throws Exception {
        mvc.perform(get(URL).with(account(INACTIVO, true)))
                .andExpect(status().isForbidden());

        mvc.perform(get(URL).with(account(ESTUDIANTE, true)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unverifiedTeacherReceives403() throws Exception {
        mvc.perform(get(URL).with(account(DOCENTE_A, false)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutAuthenticationReceives401() throws Exception {
        mvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void teacherCanListOnlyStudentsInTheirOwnedAssignment() throws Exception {
        mvc.perform(get(ASSIGNMENT_STUDENTS, sectionBAssignmentId)
                        .with(account(DOCENTE_B, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].studentUid").value(ESTUDIANTE))
                .andExpect(jsonPath("$[0].displayName").value("Estudiante de prueba"))
                .andExpect(jsonPath("$[1].studentUid").value(SEGUNDO_ESTUDIANTE))
                .andExpect(jsonPath("$[1].displayName").value("Segundo estudiante de prueba"));

        mvc.perform(get(ASSIGNMENT_STUDENTS, sectionBAssignmentId)
                        .with(account(DOCENTE_A, true)))
                .andExpect(status().isNotFound());

        mvc.perform(get(ASSIGNMENT_STUDENTS, sectionBAssignmentId)
                        .with(account(DOCENTE_B, false)))
                .andExpect(status().isForbidden());

        mvc.perform(get(ASSIGNMENT_STUDENTS, sectionBAssignmentId)
                        .with(account(ESTUDIANTE, true)))
                .andExpect(status().isForbidden());
    }

    private static RequestPostProcessor account(String uid, boolean emailVerified) {
        return jwt().jwt(token -> token
                .subject(uid)
                .claim("email_verified", emailVerified));
    }
}