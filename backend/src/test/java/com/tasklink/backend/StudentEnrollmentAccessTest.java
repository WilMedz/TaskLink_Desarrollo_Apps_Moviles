package com.tasklink.backend;

import com.tasklink.backend.academic.SchoolSection;
import com.tasklink.backend.academic.SchoolSectionRepository;
import com.tasklink.backend.academic.StudentEnrollmentRepository;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudentEnrollmentAccessTest {

    private static final String URL = "/api/admin/student-enrollments";
    private static final String ADMIN = "test-enrollment-admin";
    private static final String STUDENT = "test-enrollment-student";
    private static final String TEACHER = "test-enrollment-teacher";
    private static final String INACTIVE = "test-enrollment-inactive";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private SchoolSectionRepository sections;

    @Autowired
    private StudentEnrollmentRepository enrollments;

    private UserAccount student;
    private SchoolSection section;

    @BeforeEach
    void prepareData() {
        accounts.saveAndFlush(new UserAccount(ADMIN, AccountRole.ADMIN));
        accounts.saveAndFlush(new UserAccount(TEACHER, AccountRole.DOCENTE));
        student = accounts.saveAndFlush(new UserAccount(STUDENT, AccountRole.ESTUDIANTE));

        UserAccount inactive = new UserAccount(INACTIVE, AccountRole.ESTUDIANTE);
        inactive.setActive(false);
        accounts.saveAndFlush(inactive);

        section = sections.saveAndFlush(new SchoolSection(2026, "4", "B"));
    }

    @Test
    void adminCanEnrollActiveStudent() throws Exception {
        mvc.perform(request(STUDENT, section.getId()).with(account(ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.studentUid").value(STUDENT))
                .andExpect(jsonPath("$.sectionId").value(is(section.getId()), Long.class));

        assertTrue(enrollments.existsByStudentAndSection(student, section));
    }

    @Test
    void duplicateReturns409() throws Exception {
        mvc.perform(request(STUDENT, section.getId()).with(account(ADMIN)))
                .andExpect(status().isCreated());

        mvc.perform(request(STUDENT, section.getId()).with(account(ADMIN)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidStudentReturns400() throws Exception {
        mvc.perform(request(TEACHER, section.getId()).with(account(ADMIN)))
                .andExpect(status().isBadRequest());

        mvc.perform(request(INACTIVE, section.getId()).with(account(ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingSectionReturns404() throws Exception {
        mvc.perform(request(STUDENT, Long.MAX_VALUE).with(account(ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherCannotCreateEnrollment() throws Exception {
        mvc.perform(request(STUDENT, section.getId()).with(account(TEACHER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutAuthenticationReturns401() throws Exception {
        mvc.perform(request(STUDENT, section.getId()))
                .andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder request(String studentUid, long sectionId) {
        return post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"studentUid":"%s","sectionId":%d}
                        """.formatted(studentUid, sectionId));
    }

    private static RequestPostProcessor account(String uid) {
        return jwt().jwt(token -> token.subject(uid).claim("email_verified", true));
    }
}