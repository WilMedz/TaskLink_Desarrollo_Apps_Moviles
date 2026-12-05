package com.tasklink.backend.academic;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:tasklink-demo-tests;DB_CLOSE_DELAY=-1",
        "app.access.bootstrap-enabled=true",
        "app.access.admin-uid=demo-test-admin",
        "app.access.docente-uid=demo-test-teacher",
        "app.access.estudiante-uid=demo-test-student",
        "app.demo.enabled=true"
})
@AutoConfigureMockMvc
class DemoAcademicDataTest {

    private static final String COURSE = "Ciencia y Tecnología (prueba)";
    private static final String TASKS_URL = "/api/student/tasks";

    @Autowired private MockMvc mvc;
    @Autowired private DemoAcademicData demo;
    @Autowired private CourseRepository courses;
    @Autowired private SchoolSectionRepository sections;
    @Autowired private TeachingAssignmentRepository assignments;
    @Autowired private StudentEnrollmentRepository enrollments;
    @Autowired private AcademicTaskRepository tasks;

    @Test
    void importedAccountsCanSeeAndSubmitToPersistentDemoTask() throws Exception {
        Long taskId = tasks.findAll().getFirst().getId();

        mvc.perform(get("/api/admin/accounts").with(account("demo-test-admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.uid == 'demo-test-student')].displayName")
                        .value(contains("Lucía Torres (prueba)")))
                .andExpect(jsonPath("$.content[?(@.uid == 'demo-test-teacher')].displayName")
                        .value(contains("Marcos Rivas (prueba)")));
        mvc.perform(get("/api/teacher/assignments").with(account("demo-test-teacher")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].courseName").value(COURSE));
        Long assignmentId = assignments.findAll().getFirst().getId();
        mvc.perform(get("/api/teacher/teaching-assignments/{assignmentId}/students", assignmentId)
                        .with(account("demo-test-teacher")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentUid").value("demo-test-student"))
                .andExpect(jsonPath("$[0].displayName").value("Lucía Torres (prueba)"));
        String attendanceUrl = "/api/teacher/teaching-assignments/" + assignmentId + "/attendance";
        String date = LocalDate.now().toString();
        mvc.perform(get(attendanceUrl).param("date", date).with(account("demo-test-teacher")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post(attendanceUrl)
                        .with(account("demo-test-teacher"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentUid":"demo-test-student","date":"%s","status":"PRESENTE"}
                                """.formatted(date)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentUid").value("demo-test-student"))
                .andExpect(jsonPath("$.date").value(date));
        mvc.perform(get(attendanceUrl).param("date", date).with(account("demo-test-teacher")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/teacher/tasks")
                        .param("assignmentId", assignmentId.toString())
                        .with(account("demo-test-teacher")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Investigar el ciclo del agua (prueba)"));
        mvc.perform(get(TASKS_URL).with(account("demo-test-student")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Investigar el ciclo del agua (prueba)"))
                .andExpect(jsonPath("$[0].submissionStatus").doesNotExist());

        MockMultipartFile file = new MockMultipartFile(
                "attachment",
                "ciclo-del-agua.pdf",
                "application/pdf",
                "%PDF-1.7 demo".getBytes(StandardCharsets.US_ASCII)
        );
        mvc.perform(multipart(TASKS_URL + "/{taskId}/submissions", taskId)
                        .file(file)
                        .with(account("demo-test-student")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ENTREGADA"));

        demo.run(null);

        assertEquals(1, courses.count());
        assertEquals(1, sections.count());
        assertEquals(1, assignments.count());
        assertEquals(1, enrollments.count());
        assertEquals(1, tasks.count());
        mvc.perform(get(TASKS_URL + "/{taskId}/submission", taskId)
                        .with(account("demo-test-student")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attachmentName").value("ciclo-del-agua.pdf"));
    }

    private static RequestPostProcessor account(String uid) {
        return jwt().jwt(token -> token.subject(uid).claim("email_verified", true));
    }
}
