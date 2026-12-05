package com.tasklink.backend;

import com.tasklink.backend.academic.SchoolSection;
import com.tasklink.backend.academic.SchoolSectionRepository;
import com.tasklink.backend.academic.StudentEnrollment;
import com.tasklink.backend.academic.StudentEnrollmentRepository;
import com.tasklink.backend.academic.Course;
import com.tasklink.backend.academic.CourseRepository;
import com.tasklink.backend.academic.TeachingAssignmentService;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudentSectionsAccessTest {

    private static final String URL = "/api/student/sections";
    private static final String ASSIGNMENTS_URL = "/api/student/assignments";
    private static final String STUDENT = "test-sections-student";
    private static final String OTHER_STUDENT = "test-sections-other-student";
    private static final String EMPTY_STUDENT = "test-sections-empty-student";
    private static final String INACTIVE_STUDENT = "test-sections-inactive-student";
    private static final String TEACHER = "test-sections-teacher";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private SchoolSectionRepository sections;

    @Autowired
    private StudentEnrollmentRepository enrollments;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private TeachingAssignmentService assignments;

    private Long ownSectionId;
    private Long otherSectionId;

    @BeforeEach
    void prepareData() {
        UserAccount student = accounts.saveAndFlush(
                new UserAccount(STUDENT, AccountRole.ESTUDIANTE)
        );
        UserAccount otherStudent = accounts.saveAndFlush(
                new UserAccount(OTHER_STUDENT, AccountRole.ESTUDIANTE)
        );
        accounts.saveAndFlush(new UserAccount(EMPTY_STUDENT, AccountRole.ESTUDIANTE));
        accounts.saveAndFlush(new UserAccount(TEACHER, AccountRole.DOCENTE));

        UserAccount inactiveStudent = new UserAccount(INACTIVE_STUDENT, AccountRole.ESTUDIANTE);
        inactiveStudent.setActive(false);
        accounts.saveAndFlush(inactiveStudent);

        SchoolSection ownSection = sections.saveAndFlush(new SchoolSection(2026, "4", "B"));
        SchoolSection otherSection = sections.saveAndFlush(new SchoolSection(2026, "5", "A"));
        ownSectionId = ownSection.getId();
        otherSectionId = otherSection.getId();

        enrollments.saveAndFlush(new StudentEnrollment(student, ownSection));
        enrollments.saveAndFlush(new StudentEnrollment(otherStudent, otherSection));

        Course ownCourse = courses.saveAndFlush(new Course("Ciencia"));
        Course otherCourse = courses.saveAndFlush(new Course("Historia"));
        assignments.create(TEACHER, ownCourse.getId(), ownSectionId);
        assignments.create(TEACHER, otherCourse.getId(), otherSectionId);
    }

    @Test
    void eachStudentReceivesOnlyTheirOwnSections() throws Exception {
        mvc.perform(get(URL).with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(is(ownSectionId), Long.class))
                .andExpect(jsonPath("$[0].grade").value("4"))
                .andExpect(jsonPath("$[0].name").value("B"))
                .andExpect(jsonPath("$[0].schoolYear").value(2026));

        mvc.perform(get(URL).with(account(OTHER_STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(is(otherSectionId), Long.class));
    }

    @Test
    void eachStudentReceivesOnlyAssignmentsFromTheirEnrolledSections() throws Exception {
        mvc.perform(get(ASSIGNMENTS_URL).with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].courseName").value("Ciencia"))
                .andExpect(jsonPath("$[0].grade").value("4"))
                .andExpect(jsonPath("$[0].sectionName").value("B"))
                .andExpect(jsonPath("$[0].period").value("2026"))
                .andExpect(jsonPath("$[0].assignmentId").isNumber());

        mvc.perform(get(ASSIGNMENTS_URL).with(account(OTHER_STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].courseName").value("Historia"));
    }

    @Test
    void studentWithoutEnrollmentReceivesEmptyList() throws Exception {
        mvc.perform(get(URL).with(account(EMPTY_STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(get(ASSIGNMENTS_URL).with(account(EMPTY_STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void teacherCannotConsultStudentSections() throws Exception {
        mvc.perform(get(URL).with(account(TEACHER, true)))
                .andExpect(status().isForbidden());

        mvc.perform(get(ASSIGNMENTS_URL).with(account(TEACHER, true)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unverifiedStudentCannotConsultSections() throws Exception {
        mvc.perform(get(URL).with(account(STUDENT, false)))
                .andExpect(status().isForbidden());

        mvc.perform(get(ASSIGNMENTS_URL).with(account(STUDENT, false)))
                .andExpect(status().isForbidden());
    }

    @Test
    void inactiveStudentCannotConsultSections() throws Exception {
        mvc.perform(get(URL).with(account(INACTIVE_STUDENT, true)))
                .andExpect(status().isForbidden());

        mvc.perform(get(ASSIGNMENTS_URL).with(account(INACTIVE_STUDENT, true)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutAuthenticationReturns401() throws Exception {
        mvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        mvc.perform(get(ASSIGNMENTS_URL))
                .andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor account(String uid, boolean emailVerified) {
        return jwt().jwt(token -> token
                .subject(uid)
                .claim("email_verified", emailVerified));
    }
}