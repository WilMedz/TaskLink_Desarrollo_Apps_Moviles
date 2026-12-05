package com.tasklink.backend;

import com.tasklink.backend.academic.Course;
import com.tasklink.backend.academic.CourseRepository;
import com.tasklink.backend.academic.SchoolSection;
import com.tasklink.backend.academic.SchoolSectionRepository;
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
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeachingAssignmentsAccessTest {

    private static final String URL = "/api/admin/teaching-assignments";
    private static final String ADMIN = "test-assignment-admin";
    private static final String DOCENTE = "test-assignment-docente";
    private static final String INACTIVO = "test-assignment-inactivo";
    private static final String ESTUDIANTE = "test-assignment-estudiante";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private SchoolSectionRepository sections;

    private Long courseId;
    private Long sectionId;

    @BeforeEach
    void prepareData() {
        accounts.saveAndFlush(new UserAccount(ADMIN, AccountRole.ADMIN));
        accounts.saveAndFlush(new UserAccount(DOCENTE, AccountRole.DOCENTE));
        accounts.saveAndFlush(new UserAccount(ESTUDIANTE, AccountRole.ESTUDIANTE));

        UserAccount inactive = new UserAccount(INACTIVO, AccountRole.DOCENTE);
        inactive.setActive(false);
        accounts.saveAndFlush(inactive);

        courseId = courses.saveAndFlush(new Course("Matemática")).getId();
        sectionId = sections.saveAndFlush(
                new SchoolSection(2026, "3.º de Secundaria", "A")
        ).getId();
    }

    @Test
    void adminCanCreateAssignment() throws Exception {
        mvc.perform(request(DOCENTE, courseId, sectionId).with(account(ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.teacherUid").value(DOCENTE))
                .andExpect(jsonPath("$.courseId").value(is(courseId), Long.class))
                .andExpect(jsonPath("$.sectionId").value(is(sectionId), Long.class));
    }

    @Test
    void adminCanListAssignmentsUsingTheFlutterResponseShape() throws Exception {
        accounts.findById(DOCENTE).orElseThrow().setDisplayName("Docente de prueba");
        mvc.perform(request(DOCENTE, courseId, sectionId).with(account(ADMIN)))
                .andExpect(status().isCreated());

        mvc.perform(get(URL).with(account(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].assignmentId").isNumber())
                .andExpect(jsonPath("$[0].courseName").value("Matemática"))
                .andExpect(jsonPath("$[0].grade").value("3.º de Secundaria"))
                .andExpect(jsonPath("$[0].sectionName").value("A"))
                .andExpect(jsonPath("$[0].period").value("2026"))
                .andExpect(jsonPath("$[0].teacherName").value("Docente de prueba"));
    }

    @Test
    void duplicateReturns409() throws Exception {
        mvc.perform(request(DOCENTE, courseId, sectionId).with(account(ADMIN)))
                .andExpect(status().isCreated());

        mvc.perform(request(DOCENTE, courseId, sectionId).with(account(ADMIN)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidTeacherReturns400() throws Exception {
        mvc.perform(request(INACTIVO, courseId, sectionId).with(account(ADMIN)))
                .andExpect(status().isBadRequest());

        mvc.perform(request(ESTUDIANTE, courseId, sectionId).with(account(ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingCourseOrSectionReturns404() throws Exception {
        mvc.perform(request(DOCENTE, Long.MAX_VALUE, sectionId).with(account(ADMIN)))
                .andExpect(status().isNotFound());

        mvc.perform(request(DOCENTE, courseId, Long.MAX_VALUE).with(account(ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherCannotCreateAssignment() throws Exception {
        mvc.perform(request(DOCENTE, courseId, sectionId).with(account(DOCENTE)))
                .andExpect(status().isForbidden());

        mvc.perform(get(URL).with(account(DOCENTE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutAuthenticationReturns401() throws Exception {
        mvc.perform(request(DOCENTE, courseId, sectionId))
                .andExpect(status().isUnauthorized());

        mvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder request(
            String teacherUid, long courseId, long sectionId
    ) {
        return post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"teacherUid":"%s","courseId":%d,"sectionId":%d}
                        """.formatted(teacherUid, courseId, sectionId));
    }

    private static RequestPostProcessor account(String uid) {
        return jwt().jwt(token -> token
                .subject(uid)
                .claim("email_verified", true));
    }
}