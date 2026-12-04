package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import java.time.LocalDate;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeacherTasksAccessTest {

    private static final String DOCENTE = "test-task-docente";
    private static final String OTRO_DOCENTE = "test-task-otro-docente";
    private static final String ESTUDIANTE = "test-task-estudiante";

    @Autowired private MockMvc mvc;
    @Autowired private UserAccountRepository accounts;
    @Autowired private CourseRepository courses;
    @Autowired private SchoolSectionRepository sections;
    @Autowired private TeachingAssignmentRepository assignments;

    private Long assignmentId;
    private LocalDate dueDate;

    @BeforeEach
    void prepareData() {
        UserAccount teacher = accounts.saveAndFlush(
                new UserAccount(DOCENTE, AccountRole.DOCENTE)
        );
        accounts.saveAndFlush(new UserAccount(OTRO_DOCENTE, AccountRole.DOCENTE));
        accounts.saveAndFlush(new UserAccount(ESTUDIANTE, AccountRole.ESTUDIANTE));

        dueDate = LocalDate.now().plusDays(7);
        Course course = courses.saveAndFlush(new Course("Ciencias para tareas"));
        SchoolSection section = sections.saveAndFlush(
                new SchoolSection(dueDate.getYear(), "4", "B")
        );
        assignmentId = assignments.saveAndFlush(
                new TeachingAssignment(teacher, course, section)
        ).getId();
    }

    @Test
    void teacherCanPublishForOwnAssignment() throws Exception {
        mvc.perform(request().with(account(DOCENTE, true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.assignmentId").value(is(assignmentId), Long.class))
                .andExpect(jsonPath("$.title").value("Investigar el ciclo del agua"))
                .andExpect(jsonPath("$.dueDate").value(dueDate.toString()))
                .andExpect(jsonPath("$.status").value("PUBLICADA"));

        mvc.perform(listTasks().with(account(DOCENTE, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Investigar el ciclo del agua"));
    }

    @Test
    void teacherCanOpenACourseWithoutPublishedTasks() throws Exception {
        mvc.perform(listTasks().with(account(DOCENTE, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void publishedTaskListRequiresVerifiedOwner() throws Exception {
        mvc.perform(listTasks().with(account(OTRO_DOCENTE, true)))
                .andExpect(status().isNotFound());
        mvc.perform(listTasks().with(account(ESTUDIANTE, true)))
                .andExpect(status().isForbidden());
        mvc.perform(listTasks().with(account(DOCENTE, false)))
                .andExpect(status().isForbidden());
        mvc.perform(listTasks()).andExpect(status().isUnauthorized());
    }

    @Test
    void anotherTeacherCannotPublishForTheAssignment() throws Exception {
        mvc.perform(request().with(account(OTRO_DOCENTE, true)))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentCannotPublish() throws Exception {
        mvc.perform(request().with(account(ESTUDIANTE, true)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unverifiedTeacherCannotPublish() throws Exception {
        mvc.perform(request().with(account(DOCENTE, false)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutAuthenticationReturns401() throws Exception {
        mvc.perform(request())
                .andExpect(status().isUnauthorized());
    }

    private MockHttpServletRequestBuilder request() {
        return post("/api/teacher/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "assignmentId": %d,
                          "title": "Investigar el ciclo del agua",
                          "description": "Dibuja y explica sus etapas.",
                          "dueDate": "%s"
                        }
                        """.formatted(assignmentId, dueDate));
    }

    private MockHttpServletRequestBuilder listTasks() {
        return get("/api/teacher/tasks").param("assignmentId", assignmentId.toString());
    }

    private static RequestPostProcessor account(String uid, boolean verified) {
        return jwt().jwt(token -> token
                .subject(uid)
                .claim("email_verified", verified));
    }
}
