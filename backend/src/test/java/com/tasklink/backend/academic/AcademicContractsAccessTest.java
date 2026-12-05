package com.tasklink.backend.academic;

import com.jayway.jsonpath.JsonPath;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:tasklink-academic-http-tests;DB_CLOSE_DELAY=-1",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureMockMvc
@Transactional
class AcademicContractsAccessTest {

    private static final String ADMIN = "contracts-admin";
    private static final String TEACHER = "contracts-teacher";
    private static final String OUTSIDE_TEACHER = "contracts-other-teacher";
    private static final String STUDENT = "contracts-student";
    private static final String OUTSIDE_STUDENT = "contracts-other-student";
    private static final String GUARDIAN = "contracts-guardian";
    private static final String SECOND_GUARDIAN = "contracts-second-guardian";
    private static final String OUTSIDE_GUARDIAN = "contracts-other-guardian";
    private static final String LINKS = "/api/admin/guardian-links";
    private static final String CHILD = "/api/tutor/students/" + STUDENT;
    private static final String AUDIT = "/api/admin/audit-logs";
    private static final LocalDate DATE = LocalDate.of(2026, 6, 10);
    private static final byte[] FILE = "%PDF-1.7 evidence fixture".getBytes(StandardCharsets.US_ASCII);

    @Autowired private MockMvc mvc;
    @Autowired private UserAccountRepository accounts;
    @Autowired private CourseRepository courses;
    @Autowired private SchoolSectionRepository sections;
    @Autowired private TeachingAssignmentRepository assignments;
    @Autowired private StudentEnrollmentRepository enrollments;
    @Autowired private AcademicTaskRepository tasks;
    @Autowired private TaskSubmissionRepository submissions;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager entityManager;

    private TeachingAssignment assignment;
    private UserAccount student;
    private String classRoute;

    @BeforeEach
    void setUp() {
        var teacher = saveAccount(TEACHER, AccountRole.DOCENTE);
        saveAccount(OUTSIDE_TEACHER, AccountRole.DOCENTE);
        saveAccount(ADMIN, AccountRole.ADMIN);
        student = saveAccount(STUDENT, AccountRole.ESTUDIANTE);
        saveAccount(OUTSIDE_STUDENT, AccountRole.ESTUDIANTE);
        saveAccount(GUARDIAN, AccountRole.TUTOR);
        saveAccount(SECOND_GUARDIAN, AccountRole.TUTOR);
        saveAccount(OUTSIDE_GUARDIAN, AccountRole.TUTOR);
        var section = sections.save(new SchoolSection(2026, "5", "A", "2026-1"));
        assignment = assignments.save(new TeachingAssignment(teacher, courses.save(new Course("Taller académico")), section));
        enrollments.save(new StudentEnrollment(student, section));
        classRoute = "/api/teacher/teaching-assignments/" + assignment.getId();
    }

    @Test
    void adminLinksAndUnlinksAndTheFamilySeesOnlyItsChildren() throws Exception {
        long link = link(GUARDIAN);
        mvc.perform(get(LINKS).with(account(ADMIN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].studentUid").value(STUDENT));
        mvc.perform(get("/api/tutor/students").with(account(GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentUid").value(STUDENT));
        mvc.perform(get("/api/tutor/students").with(account(OUTSIDE_GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(LINKS).with(account(GUARDIAN))).andExpect(status().isForbidden());
        mvc.perform(get(LINKS)).andExpect(status().isUnauthorized());
        mvc.perform(json(post(LINKS).with(account(ADMIN)), linkRequest(GUARDIAN))).andExpect(status().isConflict());
        mvc.perform(json(post(LINKS).with(account(ADMIN)), linkRequest(OUTSIDE_TEACHER))).andExpect(status().isNotFound());
        mvc.perform(delete(LINKS + "/{id}", link).with(account(ADMIN))).andExpect(status().isNoContent());
        mvc.perform(get("/api/tutor/students").with(account(GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void adminCanEditAndDeleteCoursesWithSafeDependencyChecks() throws Exception {
        long assignedCourseId = assignment.getCourse().getId();
        mvc.perform(json(put("/api/admin/courses/{courseId}", assignedCourseId).with(account(ADMIN)),
                        "{\"name\":\"Taller actualizado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(assignedCourseId))
                .andExpect(jsonPath("$.name").value("Taller actualizado"));

        mvc.perform(json(put("/api/admin/courses/{courseId}", assignedCourseId).with(account(TEACHER)),
                        "{\"name\":\"Cambio no autorizado\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/courses/{courseId}", assignedCourseId).with(account(ADMIN)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "No se puede eliminar el curso porque está vinculado a una asignación docente."
                ));

        Course unused = courses.saveAndFlush(new Course("Curso sin asignaciones"));
        mvc.perform(delete("/api/admin/courses/{courseId}", unused.getId()).with(account(ADMIN)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/courses/{courseId}", unused.getId()).with(account(ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void noticesAreDeliveredPerTutorAndAcknowledgementIsPrivateAndIdempotent() throws Exception {
        long link = link(GUARDIAN);
        link(SECOND_GUARDIAN);
        String notice = """
                {"studentUid":"%s","message":"Revisar el progreso en el curso"}
                """.formatted(STUDENT);
        mvc.perform(json(post(classRoute + "/guardian-notices").with(account(OUTSIDE_TEACHER)), notice))
                .andExpect(status().isNotFound());
        mvc.perform(json(post(classRoute + "/guardian-notices").with(account(TEACHER)), notice))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.noticeIds.length()").value(2));

        var inbox = mvc.perform(get("/api/tutor/notices").with(account(GUARDIAN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].readAt").doesNotExist())
                .andExpect(jsonPath("$.items[0].guardianReply").doesNotExist()).andReturn();
        long id = id(inbox, "$.items[0].id");
        String readRoute = "/api/tutor/notices/" + id + "/read";

        mvc.perform(put(readRoute).with(account(GUARDIAN)))
                .andExpect(status().isBadRequest());
        mvc.perform(json(put(readRoute).with(account(GUARDIAN)), "{\"guardianReply\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("La respuesta del tutor es obligatoria."));
        mvc.perform(json(put(readRoute).with(account(SECOND_GUARDIAN)),
                        "{\"guardianReply\":\"Recibido\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(json(put(readRoute).with(account(STUDENT)),
                        "{\"guardianReply\":\"Recibido\"}"))
                .andExpect(status().isForbidden());
        var read = mvc.perform(json(put(readRoute).with(account(GUARDIAN)),
                        "{\"guardianReply\":\"Revisaremos el aviso.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").isString())
                .andExpect(jsonPath("$.guardianReply").value("Revisaremos el aviso."))
                .andExpect(jsonPath("$.repliedAt").isString()).andReturn();
        String firstRead = JsonPath.read(read.getResponse().getContentAsString(), "$.readAt");
        String firstReplyDate = JsonPath.read(read.getResponse().getContentAsString(), "$.repliedAt");
        mvc.perform(json(put(readRoute).with(account(GUARDIAN)),
                        "{\"guardianReply\":\"Esta respuesta repetida no debe reemplazar la primera.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").value(firstRead))
                .andExpect(jsonPath("$.repliedAt").value(firstReplyDate))
                .andExpect(jsonPath("$.guardianReply").value("Revisaremos el aviso."));
        mvc.perform(get("/api/tutor/notices").with(account(SECOND_GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].readAt").doesNotExist())
                .andExpect(jsonPath("$.items[0].guardianReply").doesNotExist());
        var teacherNotices = mvc.perform(get(classRoute + "/guardian-notices").with(account(TEACHER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        List<?> noticesWithReply = JsonPath.read(
                teacherNotices.getResponse().getContentAsString(),
                "$[?(@.guardianReply == 'Revisaremos el aviso.')]"
        );
        assertEquals(1, noticesWithReply.size());
        mvc.perform(get(classRoute + "/guardian-notices").with(account(OUTSIDE_TEACHER)))
                .andExpect(status().isNotFound());

        mvc.perform(delete(LINKS + "/{id}", link).with(account(ADMIN))).andExpect(status().isNoContent());
        mvc.perform(get("/api/tutor/notices").with(account(GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(json(put(readRoute).with(account(GUARDIAN)),
                        "{\"guardianReply\":\"Respuesta tardía\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherAttendanceEditsAndDeletesRequireAnAuditReason() throws Exception {
        long id = attendance("TARDANZA", DATE);
        String route = classRoute + "/attendance/" + id;
        mvc.perform(json(put(route).with(account(TEACHER)), "{\"status\":\"PRESENTE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El motivo de la edición es obligatorio."));
        mvc.perform(json(put(route).with(account(TEACHER)),
                        "{\"status\":\"PRESENTE\",\"reason\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El motivo de la edición es obligatorio."));
        mvc.perform(json(put(route).with(account(OUTSIDE_TEACHER)),
                        "{\"status\":\"PRESENTE\",\"reason\":\"Corrección\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(json(put(route).with(account(TEACHER)),
                        "{\"status\":\"JUSTIFICADA\",\"reason\":\"Corrección\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/student/attendance").with(account(STUDENT)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].status").value("TARDANZA"));
        mvc.perform(get("/api/student/attendance").with(account(OUTSIDE_STUDENT)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(json(put(route).with(account(TEACHER)),
                        "{\"status\":\"PRESENTE\",\"reason\":\" Marcación corregida \"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PRESENTE"));
        mvc.perform(get(classRoute + "/attendance").param("date", DATE.toString()).with(account(TEACHER)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PRESENTE"));
        mvc.perform(json(delete(route).with(account(TEACHER)), "{}")).andExpect(status().isBadRequest());
        mvc.perform(json(delete(route).with(account(TEACHER)), "{\"reason\":\"Registro equivocado\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(AUDIT).with(account(ADMIN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].action").value("ELIMINAR"))
                .andExpect(jsonPath("$.items[1].reason").value("Marcación corregida"));
        mvc.perform(get(AUDIT).with(account(TEACHER))).andExpect(status().isForbidden());
    }

    @Test
    void attendanceFiltersBeforePaginatingAndKeepsStudentScope() throws Exception {
        link(GUARDIAN);
        attendance("TARDANZA", DATE);
        attendance("FALTA", DATE.plusDays(1));
        attendance("PRESENTE", DATE.plusDays(2));

        mvc.perform(get("/api/student/attendance").param("status", "TARDANZA")
                        .param("size", "1").with(account(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].status").value("TARDANZA"));
        mvc.perform(get(CHILD + "/attendance").param("status", "FALTA,JUSTIFICADA")
                        .param("size", "1").with(account(GUARDIAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].status").value("FALTA"));
        mvc.perform(get(CHILD + "/attendance").param("status", "FALTA")
                        .with(account(OUTSIDE_GUARDIAN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void linkedTutorSuppliesEvidenceAndOnlyAssignedTeacherApprovesIt() throws Exception {
        long link = link(GUARDIAN);
        long id = attendance("FALTA", DATE);
        long presentId = attendance("PRESENTE", DATE.plusDays(1));
        String submit = "/api/tutor/attendance/" + id + "/justification";
        String review = classRoute + "/attendance/" + id + "/justification";
        mvc.perform(multipart(submit).file(pdf()).with(account(OUTSIDE_GUARDIAN))).andExpect(status().isNotFound());
        mvc.perform(multipart("/api/tutor/attendance/" + presentId + "/justification").file(pdf())
                        .with(account(GUARDIAN))).andExpect(status().isConflict());
        mvc.perform(multipart(submit).file(pdf()).with(account(GUARDIAN))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.submittedAt").isString()).andExpect(jsonPath("$.approvedAt").doesNotExist());
        mvc.perform(multipart(submit).file(pdf()).with(account(GUARDIAN))).andExpect(status().isConflict());
        mvc.perform(get(classRoute + "/justifications").with(account(TEACHER))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileName").value("evidencia.pdf"));
        mvc.perform(get(review + "/evidence").with(account(OUTSIDE_TEACHER))).andExpect(status().isNotFound());
        mvc.perform(get(review + "/evidence").with(account(TEACHER))).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("evidencia.pdf")))
                .andExpect(content().bytes(FILE));
        mvc.perform(json(put(review + "/approve").with(account(TEACHER)), "{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(json(put(review + "/approve").with(account(OUTSIDE_TEACHER)), "{\"reason\":\"Validez\"}"))
                .andExpect(status().isNotFound());
        for (int repetition = 0; repetition < 2; repetition++) {
            mvc.perform(json(put(review + "/approve").with(account(TEACHER)), "{\"reason\":\"Constancia revisada\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.approvedAt").isString())
                    .andExpect(jsonPath("$.status").value("JUSTIFICADA"));
        }
        mvc.perform(get(CHILD + "/attendance").with(account(GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[1].status").value("JUSTIFICADA"));
        mvc.perform(get(AUDIT).with(account(ADMIN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].entityId").value(id));
        mvc.perform(delete(LINKS + "/{id}", link).with(account(ADMIN))).andExpect(status().isNoContent());
        mvc.perform(get(CHILD + "/attendance").with(account(GUARDIAN))).andExpect(status().isNotFound());
        mvc.perform(json(delete(classRoute + "/attendance/" + id).with(account(TEACHER)),
                        "{\"reason\":\"Se registró en una fecha incorrecta\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(review + "/evidence").with(account(TEACHER))).andExpect(status().isNotFound());
    }

    @Test
    void incidentVisibilityNeverIncludesStudentAndEditsAreAudited() throws Exception {
        link(GUARDIAN);
        long id = incident();
        String route = classRoute + "/incidents/" + id;
        mvc.perform(get(classRoute + "/incidents").param("date", DATE.toString()).with(account(TEACHER)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].date").value(DATE.toString()));
        mvc.perform(get(CHILD + "/incidents").with(account(GUARDIAN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get(CHILD + "/incidents").with(account(OUTSIDE_GUARDIAN))).andExpect(status().isNotFound());
        mvc.perform(get(CHILD + "/incidents").with(account(STUDENT))).andExpect(status().isForbidden());
        mvc.perform(get("/api/student/incidents").with(account(STUDENT))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/incidents").with(account(ADMIN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1));

        String change = """
                {"date":"%s","description":"Descripción corregida","reason":"Revisión del registro"}
                """.formatted(DATE);
        mvc.perform(json(put(route).with(account(TEACHER)), """
                {"date":"%s","description":"Descripción corregida","reason":" "}
                """.formatted(DATE))).andExpect(status().isBadRequest());
        mvc.perform(json(put(route).with(account(TEACHER)), change)).andExpect(status().isOk());
        mvc.perform(json(delete(route).with(account(TEACHER)), "{\"reason\":\"Incidencia duplicada\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(AUDIT).with(account(ADMIN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].entityType").value("INCIDENT_RECORD"));
    }

    @Test
    void materialsAreAvailableOnlyToTheTeacherAndEnrolledStudents() throws Exception {
        String route = classRoute + "/materials";
        mvc.perform(multipart(route).file(pdf()).param("title", "Guía").with(account(OUTSIDE_TEACHER)))
                .andExpect(status().isNotFound());
        long id = id(mvc.perform(multipart(route).file(pdf()).param("title", "Guía").with(account(TEACHER)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fileName").value("evidencia.pdf")).andReturn(), "$.id");
        mvc.perform(get(route).with(account(TEACHER))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/student/materials").with(account(STUDENT))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Guía"));
        mvc.perform(get("/api/student/materials").with(account(OUTSIDE_STUDENT))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/student/materials/{id}/download", id).with(account(OUTSIDE_STUDENT)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/student/materials/{id}/download", id).with(account(STUDENT)))
                .andExpect(status().isOk()).andExpect(content().bytes(FILE));
        mvc.perform(delete(route + "/{id}", id).with(account(OUTSIDE_TEACHER))).andExpect(status().isNotFound());
        mvc.perform(delete(route + "/{id}", id).with(account(TEACHER))).andExpect(status().isNoContent());
        mvc.perform(get("/api/student/materials/{id}/download", id).with(account(STUDENT)))
                .andExpect(status().isNotFound());
    }

    @Test
    void dashboardsAggregateOnlyTheAuthorizedScopeAndDoNotExposeTaskLists() throws Exception {
        link(GUARDIAN);
        attendance("TARDANZA", DATE);
        attendance("FALTA", DATE.plusDays(1));
        incident();
        var published = tasks.save(new AcademicTask(assignment, "Práctica 1", "", DATE));
        tasks.save(new AcademicTask(assignment, "Práctica 2", "", DATE));
        var graded = new TaskSubmission(published, student, "", java.time.Instant.now(), TaskSubmission.Status.ENTREGADA);
        graded.grade(18, "Bien");
        submissions.save(graded);

        mvc.perform(get(CHILD + "/dashboard").with(account(GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.tardanzas").value(1)).andExpect(jsonPath("$.faltas").value(1))
                .andExpect(jsonPath("$.justificadas").value(0)).andExpect(jsonPath("$.incidencias").value(1))
                .andExpect(jsonPath("$.promedio").value(18.0)).andExpect(jsonPath("$.entregasCalificadas").value(1))
                .andExpect(jsonPath("$.progresoEntregas.tareasPublicadas").value(2))
                .andExpect(jsonPath("$.progresoEntregas.tareasEntregadas").value(1))
                .andExpect(jsonPath("$.progresoEntregas.tareasPendientes").value(1))
                .andExpect(jsonPath("$.tareas").doesNotExist());
        mvc.perform(get(CHILD + "/dashboard").with(account(OUTSIDE_GUARDIAN))).andExpect(status().isNotFound());
        mvc.perform(get(classRoute + "/dashboard").with(account(TEACHER))).andExpect(status().isOk())
                .andExpect(jsonPath("$.estudiantesActivos").value(1)).andExpect(jsonPath("$.asistencia.faltas").value(1))
                .andExpect(jsonPath("$.entregasCalificadas").value(1)).andExpect(jsonPath("$.incidencias").value(1));
        mvc.perform(get(classRoute + "/dashboard").with(account(OUTSIDE_TEACHER))).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/dashboard").with(account(ADMIN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.cuentasActivasPorRol.ESTUDIANTE").value(2))
                .andExpect(jsonPath("$.tareasPublicadas").value(2)).andExpect(jsonPath("$.asistencia.tardanzas").value(1));
        mvc.perform(get("/api/admin/dashboard").with(account(TEACHER))).andExpect(status().isForbidden());
        mvc.perform(get("/api/student/grades").with(account(STUDENT))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].grade").value(18));
        mvc.perform(get("/api/student/grades").with(account(OUTSIDE_STUDENT))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void academicEventsNotifyOnlyTheIntendedAccount() throws Exception {
        student.setDisplayName("María Prueba");
        accounts.saveAndFlush(student);
        long guardianLink = link(GUARDIAN);
        incident();
        mvc.perform(json(post(classRoute + "/guardian-notices").with(account(TEACHER)), """
                {"studentUid":"%s","message":"Revisar el cuaderno"}
                """.formatted(STUDENT))).andExpect(status().isCreated());
        long absence = attendance("FALTA", DATE);
        mvc.perform(multipart("/api/tutor/attendance/{id}/justification", absence).file(pdf())
                .with(account(GUARDIAN))).andExpect(status().isCreated());

        long taskId = id(mvc.perform(json(post("/api/teacher/tasks").with(account(TEACHER)), """
                {"assignmentId":%d,"title":"Actividad de prueba","description":"","dueDate":"%s"}
                """.formatted(assignment.getId(), LocalDate.now().plusDays(2))))
                .andExpect(status().isCreated()).andReturn(), "$.id");
        var submission = submissions.saveAndFlush(new TaskSubmission(
                tasks.findById(taskId).orElseThrow(), student, "", java.time.Instant.now(), TaskSubmission.Status.ENTREGADA));
        mvc.perform(json(put("/api/teacher/tasks/{taskId}/submissions/{id}/grade", taskId, submission.getId())
                .with(account(TEACHER)), "{\"grade\":18}")).andExpect(status().isOk());

        String inbox = "/api/notices";
        mvc.perform(get(inbox).with(account(GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].kind").value("GUARDIAN_NOTICE"))
                .andExpect(jsonPath("$[0].message").value(containsString("María Prueba")))
                .andExpect(jsonPath("$[1].kind").value("INCIDENT"))
                .andExpect(jsonPath("$[1].message").value(containsString("María Prueba")));
        mvc.perform(get(inbox).with(account(TEACHER))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].kind").value("JUSTIFICATION_SUBMITTED"));
        mvc.perform(get(inbox).with(account(STUDENT))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].kind").value("TASK_GRADED"))
                .andExpect(jsonPath("$[1].kind").value("TASK_PUBLISHED"));
        for (String other : java.util.List.of(OUTSIDE_GUARDIAN, OUTSIDE_TEACHER, OUTSIDE_STUDENT)) {
            mvc.perform(get(inbox).with(account(other))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        }
        mvc.perform(get(inbox)).andExpect(status().isUnauthorized());
        mvc.perform(delete(LINKS + "/{id}", guardianLink).with(account(ADMIN))).andExpect(status().isNoContent());
        entityManager.flush();
        mvc.perform(get(inbox).with(account(GUARDIAN))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void pushDeviceFollowsTheSignedInAccountAndOnlyItsOwnerCanUnregister() throws Exception {
        String route = "/api/devices";
        String token = "tasklink-integration-test-device";
        String body = "{\"fcmToken\":\"" + token + "\"}";
        String ownerQuery = "select uid from tasklink_push_device where token_value = ?";
        mvc.perform(json(put(route), body)).andExpect(status().isUnauthorized());
        mvc.perform(json(put(route).with(account(STUDENT)), body)).andExpect(status().isNoContent());
        mvc.perform(json(delete(route).with(account(OUTSIDE_STUDENT)), body)).andExpect(status().isNoContent());
        assertEquals(STUDENT, jdbc.queryForObject(ownerQuery, String.class, token));
        mvc.perform(json(put(route).with(account(GUARDIAN)), body)).andExpect(status().isNoContent());
        mvc.perform(json(delete(route).with(account(STUDENT)), body)).andExpect(status().isNoContent());
        assertEquals(GUARDIAN, jdbc.queryForObject(ownerQuery, String.class, token));
        mvc.perform(json(delete(route).with(account(GUARDIAN)), body)).andExpect(status().isNoContent());
        assertEquals(0, jdbc.queryForList(ownerQuery, String.class, token).size());
    }

    private long link(String guardian) throws Exception {
        return id(mvc.perform(json(post(LINKS).with(account(ADMIN)), linkRequest(guardian)))
                .andExpect(status().isCreated()).andReturn(), "$.id");
    }

    private long attendance(String status, LocalDate date) throws Exception {
        return id(mvc.perform(json(post(classRoute + "/attendance").with(account(TEACHER)), """
                {"studentUid":"%s","date":"%s","status":"%s"}
                """.formatted(STUDENT, date, status))).andExpect(status().isCreated()).andReturn(), "$.id");
    }

    private long incident() throws Exception {
        return id(mvc.perform(json(post(classRoute + "/incidents").with(account(TEACHER)), """
                {"studentUid":"%s","date":"%s","description":"Llegó al salón después del descanso"}
                """.formatted(STUDENT, DATE))).andExpect(status().isCreated()).andReturn(), "$.id");
    }

    private UserAccount saveAccount(String uid, AccountRole role) {
        return accounts.save(new UserAccount(uid, role));
    }

    private static long id(MvcResult result, String path) throws Exception {
        Number id = JsonPath.read(result.getResponse().getContentAsString(), path);
        return id.longValue();
    }

    private static String linkRequest(String guardian) {
        return """
                {"guardianUid":"%s","studentUid":"%s"}
                """.formatted(guardian, STUDENT);
    }

    private static MockMultipartFile pdf() {
        return new MockMultipartFile("file", "evidencia.pdf", "application/pdf", FILE);
    }

    private static RequestPostProcessor account(String uid) {
        return jwt().jwt(token -> token.subject(uid).claim("email_verified", true));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
