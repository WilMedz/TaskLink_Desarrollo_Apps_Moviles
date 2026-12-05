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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import com.jayway.jsonpath.JsonPath;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudentTasksAccessTest {

    private static final String URL = "/api/student/tasks";
    private static final String STUDENT = "test-task-reader";
    private static final String UNENROLLED = "test-task-unenrolled";
    private static final String TEACHER = "test-task-reader-teacher";
    private Long taskIdB;
    private Long taskIdC;
    private Long lateTaskId;

    @Autowired private MockMvc mvc;
    @Autowired private UserAccountRepository accounts;
    @Autowired private CourseRepository courses;
    @Autowired private SchoolSectionRepository sections;
    @Autowired private TeachingAssignmentRepository assignments;
    @Autowired private StudentEnrollmentRepository enrollments;
    @Autowired private AcademicTaskRepository tasks;

    @BeforeEach
    void prepareTasks() {
        UserAccount student = accounts.save(new UserAccount(STUDENT, AccountRole.ESTUDIANTE));
        accounts.save(new UserAccount(UNENROLLED, AccountRole.ESTUDIANTE));
        UserAccount teacher = accounts.save(new UserAccount(TEACHER, AccountRole.DOCENTE));
        Course course = courses.save(new Course("Ciencias para consulta de tareas"));
        SchoolSection sectionB = sections.save(new SchoolSection(2026, "4", "B"));
        SchoolSection sectionC = sections.save(new SchoolSection(2026, "4", "C"));
        enrollments.save(new StudentEnrollment(student, sectionB));

        TeachingAssignment assignmentB =
                assignments.save(new TeachingAssignment(teacher, course, sectionB));
        TeachingAssignment assignmentC =
                assignments.save(new TeachingAssignment(teacher, course, sectionC));

        LocalDate deadline = LocalDate.now().plusDays(7);
        taskIdB = tasks.save(new AcademicTask(
                assignmentB, "Tarea de 4 B", "Leer capítulo 1", deadline
        )).getId();

        taskIdC = tasks.saveAndFlush(new AcademicTask(
                assignmentC, "Tarea de 4 C", "Leer capítulo 2", deadline
        )).getId();
    }

    @Test
    void studentSeesOnlyTasksFromEnrolledSections() throws Exception {
        mvc.perform(get(URL).with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Tarea de 4 B"))
                .andExpect(jsonPath("$[0].sectionName").value("B"));
    }

    @Test
    void studentWithoutEnrollmentReceivesEmptyList() throws Exception {
        mvc.perform(get(URL).with(account(UNENROLLED, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void teacherAndUnverifiedStudentAreDenied() throws Exception {
        mvc.perform(get(URL).with(account(TEACHER, true)))
                .andExpect(status().isForbidden());
        mvc.perform(get(URL).with(account(STUDENT, false)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutTokenReturns401() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void studentCanSubmitAndRetryWithoutCreatingAnotherSubmission() throws Exception {
        mvc.perform(post(URL + "/{taskId}/submissions", taskIdB)
                        .with(account(STUDENT, true))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"comment":"Completé la actividad."}
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.submittedAt").exists())
                .andExpect(jsonPath("$.status").value("ENTREGADA"))
                .andExpect(jsonPath("$.created").value(true));

        mvc.perform(post(URL + "/{taskId}/submissions", taskIdB)
                        .with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comment").value("Completé la actividad."))
                .andExpect(jsonPath("$.created").value(false));
        mvc.perform(get(URL).with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].submissionStatus").value("ENTREGADA"));
    }

    @Test
    void studentCannotSubmitForAnotherSection() throws Exception {
        mvc.perform(post(URL + "/{taskId}/submissions", taskIdC)
                        .with(account(STUDENT, true)))
                .andExpect(status().isNotFound());
    }

    @Test
    void submissionAfterDueDateIsRecordedAsLate() throws Exception {
        AcademicTask taskB = tasks.findById(taskIdB).orElseThrow();
        Long lateTaskId = tasks.saveAndFlush(new AcademicTask(
                taskB.getAssignment(), "Tarea vencida", "", LocalDate.now().minusDays(1)
        )).getId();

        mvc.perform(post(URL + "/{taskId}/submissions", lateTaskId)
                        .with(account(STUDENT, true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ENTREGADA_TARDE"));
    }
    @Autowired
    private TaskSubmissionAttachmentRepository attachments;

    @Test
    void studentCanSubmitAndStoreAnAttachment() throws Exception {
        byte[] content = {1, 2, 3, 4};
        var file = new MockMultipartFile(
                "attachment", "actividad.pdf", "application/pdf", content
        );

        var result = mvc.perform(multipart(URL + "/{taskId}/submissions", taskIdB)
                        .file(file)
                        .param("comment", "Adjunto mi actividad.")
                        .with(account(STUDENT, true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comment").value("Adjunto mi actividad."))
                .andReturn();

        Number submissionId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        var attachment = attachments.findById(submissionId.longValue()).orElseThrow();

        assertEquals("actividad.pdf", attachment.getFileName());
        assertArrayEquals(content, attachment.getContent());

        mvc.perform(get(URL + "/{taskId}/submission", taskIdB)
                        .with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comment").value("Adjunto mi actividad."))
                .andExpect(jsonPath("$.submittedAt").exists())
                .andExpect(jsonPath("$.status").value("ENTREGADA"))
                .andExpect(jsonPath("$.attachmentName").value("actividad.pdf"))
                .andExpect(jsonPath("$.attachmentSizeBytes").value(4))
                .andExpect(jsonPath("$.attachmentType").value("PDF"));

        mvc.perform(get(URL + "/{taskId}/submission/attachment", taskIdB)
                        .with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Content-Disposition",
                        org.hamcrest.Matchers.containsString("actividad.pdf")
                ))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().bytes(content));

        mvc.perform(get(URL + "/{taskId}/submission", taskIdB)
                        .with(account(UNENROLLED, true)))
                .andExpect(status().isNotFound());
        mvc.perform(get(URL + "/{taskId}/submission/attachment", taskIdB)
                        .with(account(UNENROLLED, true)))
                .andExpect(status().isNotFound());
        mvc.perform(get(URL + "/{taskId}/submission/attachment", taskIdB)
                        .with(account(STUDENT, false)))
                .andExpect(status().isForbidden());
        mvc.perform(get(URL + "/{taskId}/submission/attachment", taskIdB)
                        .with(account(TEACHER, true)))
                .andExpect(status().isForbidden());
    }


    private static RequestPostProcessor account(String uid, boolean verified) {
        return jwt().jwt(token -> token
                .subject(uid)
                .claim("email_verified", verified));
    }

}