package com.tasklink.backend.academic;

import com.jayway.jsonpath.JsonPath;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeacherTaskSubmissionsAccessTest {

    private static final String TEACHER = "review-teacher";
    private static final String ADMIN = "review-admin";
    private static final String OTHER_TEACHER = "review-other-teacher";
    private static final String STUDENT = "review-student";
    private static final byte[] PDF = "%PDF-1.7 test submission".getBytes(StandardCharsets.US_ASCII);

    @Autowired private MockMvc mvc;
    @Autowired private UserAccountRepository accounts;
    @Autowired private CourseRepository courses;
    @Autowired private SchoolSectionRepository sections;
    @Autowired private TeachingAssignmentRepository assignments;
    @Autowired private StudentEnrollmentRepository enrollments;
    @Autowired private AcademicTaskRepository tasks;

    private String studentTask;
    private String reviewList;
    private String reviewFile;
    private String reviewGrade;
    private String otherTaskSubmission;

    @BeforeEach
    void submitAttachment() throws Exception {
        var teacher = accounts.save(new UserAccount(TEACHER, AccountRole.DOCENTE));
        accounts.save(new UserAccount(ADMIN, AccountRole.ADMIN));
        accounts.save(new UserAccount(OTHER_TEACHER, AccountRole.DOCENTE));
        var student = new UserAccount(STUDENT, AccountRole.ESTUDIANTE);
        student.setDisplayName("Lucía Torres");
        accounts.save(student);

        var course = courses.save(new Course("Ciencias para revisar entregas"));
        var section = sections.save(new SchoolSection(LocalDate.now().getYear(), "4", "A"));
        var assignment = assignments.save(new TeachingAssignment(teacher, course, section));
        enrollments.save(new StudentEnrollment(student, section));
        var dueDate = LocalDate.now().plusDays(7);
        var task = tasks.save(new AcademicTask(assignment, "Ciclo del agua", "", dueDate));
        var anotherTask = tasks.save(new AcademicTask(assignment, "Estados del agua", "", dueDate));

        studentTask = "/api/student/tasks/" + task.getId();
        var response = mvc.perform(multipart(studentTask + "/submissions")
                        .file(new MockMultipartFile("attachment", "esquema.pdf", "application/pdf", PDF))
                        .param("comment", "Adjunto mi esquema.")
                        .with(account(STUDENT, true)))
                .andExpect(status().isCreated())
                .andReturn();
        Number submissionId = JsonPath.read(response.getResponse().getContentAsString(), "$.id");

        reviewList = "/api/teacher/tasks/" + task.getId() + "/submissions";
        reviewFile = reviewList + "/" + submissionId + "/attachment";
        reviewGrade = reviewList + "/" + submissionId + "/grade";
        otherTaskSubmission = "/api/teacher/tasks/" + anotherTask.getId() + "/submissions/" + submissionId;
    }

    @Test
    void owningTeacherCanReviewDownloadAndEditGradeVisibleToStudent() throws Exception {
        mvc.perform(get(reviewList).with(account(TEACHER, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentName").value("Lucía Torres"))
                .andExpect(jsonPath("$[0].comment").value("Adjunto mi esquema."))
                .andExpect(jsonPath("$[0].attachmentName").value("esquema.pdf"))
                .andExpect(jsonPath("$[0].grade").doesNotExist());

        mvc.perform(get(reviewFile).with(account(TEACHER, true)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("esquema.pdf")))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().bytes(PDF));

        mvc.perform(put(reviewGrade).with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"grade":0,"feedback":"  Revisa la consigna.  "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(0))
                .andExpect(jsonPath("$.feedback").value("Revisa la consigna."));

        mvc.perform(put(reviewGrade).with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"grade":18,"feedback":"Explicaste bien las etapas.","reason":"Se revisó el PDF"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(18));

        mvc.perform(get(studentTask + "/submission").with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENTREGADA"))
                .andExpect(jsonPath("$.attachmentName").value("esquema.pdf"))
                .andExpect(jsonPath("$.grade").value(18))
                .andExpect(jsonPath("$.feedback").value("Explicaste bien las etapas."));
    }

    @Test
    void reviewRequiresVerifiedOwnerAndSubmissionFromTheRequestedTask() throws Exception {
        mvc.perform(get(reviewList)).andExpect(status().isUnauthorized());
        mvc.perform(get(reviewList).with(account(STUDENT, true))).andExpect(status().isForbidden());
        mvc.perform(get(reviewList).with(account(TEACHER, false))).andExpect(status().isForbidden());
        mvc.perform(get(reviewList).with(account(OTHER_TEACHER, true))).andExpect(status().isNotFound());
        mvc.perform(get(reviewFile).with(account(OTHER_TEACHER, true))).andExpect(status().isNotFound());
        mvc.perform(put(reviewGrade).with(account(OTHER_TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"grade\":18}"))
                .andExpect(status().isNotFound());
        mvc.perform(get(otherTaskSubmission + "/attachment").with(account(TEACHER, true)))
                .andExpect(status().isNotFound());
        mvc.perform(put(otherTaskSubmission + "/grade").with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"grade\":18}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsOutOfRangeOrMissingGrade() throws Exception {
        for (String body : new String[] {"{\"grade\":21}", "{\"grade\":-1}", "{\"grade\":18.5}", "{}"}) {
            mvc.perform(put(reviewGrade).with(account(TEACHER, true))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get(studentTask + "/submission").with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").doesNotExist());
    }

    @Test
    void gradeChangesRequireReasonAndAuditWhileDeletionPreservesTheSubmission() throws Exception {
        mvc.perform(put(reviewGrade).with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"grade\":15}"))
                .andExpect(status().isOk());
        mvc.perform(put(reviewGrade).with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"grade\":18,\"reason\":\"  \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/student/grades").with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].grade").value(15));
        mvc.perform(get("/api/admin/audit-logs").with(account(ADMIN, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));

        mvc.perform(put(reviewGrade).with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"grade":18,"reason":"Revisión de la rúbrica"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(delete(reviewGrade).with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(delete(reviewGrade).with(account(OTHER_TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Revisión\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete(reviewGrade).with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Reevaluación pendiente\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(studentTask + "/submission").with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").doesNotExist())
                .andExpect(jsonPath("$.attachmentName").value("esquema.pdf"));
        mvc.perform(get("/api/admin/audit-logs?size=1").with(account(ADMIN, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].action").value("ELIMINAR"))
                .andExpect(jsonPath("$.items[0].actorUid").value(TEACHER))
                .andExpect(jsonPath("$.items[0].entityType").value("TASK_SUBMISSION"));
        mvc.perform(get("/api/admin/audit-logs?page=1&size=1").with(account(ADMIN, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reason").value("Revisión de la rúbrica"));
    }

    private static RequestPostProcessor account(String uid, boolean verified) {
        return jwt().jwt(token -> token.subject(uid).claim("email_verified", verified));
    }
}
