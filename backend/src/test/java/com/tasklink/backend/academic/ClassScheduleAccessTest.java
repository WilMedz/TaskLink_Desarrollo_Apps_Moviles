package com.tasklink.backend.academic;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassScheduleAccessTest {

    private static final String ADMIN = "schedule-admin";
    private static final String TEACHER = "schedule-teacher";
    private static final String OTHER_TEACHER = "schedule-another-teacher";
    private static final String STUDENT = "schedule-student";
    private static final String OUTSIDER = "schedule-outside-section";
    private static final String STUDENT_SCHEDULE = "/api/student/schedule";
    private static final String TEACHER_SCHEDULE = "/api/teacher/schedule";

    @Autowired private MockMvc mvc;
    @Autowired private UserAccountRepository accounts;
    @Autowired private CourseRepository courses;
    @Autowired private SchoolSectionRepository sections;
    @Autowired private TeachingAssignmentRepository assignments;
    @Autowired private StudentEnrollmentRepository enrollments;

    private String ownSchedule;
    private String otherSchedule;

    @BeforeEach
    void createAssignmentsInTwoPeriods() {
        var teacher = accounts.save(new UserAccount(TEACHER, AccountRole.DOCENTE));
        var otherTeacher = accounts.save(new UserAccount(OTHER_TEACHER, AccountRole.DOCENTE));
        var student = accounts.save(new UserAccount(STUDENT, AccountRole.ESTUDIANTE));
        var outsider = accounts.save(new UserAccount(OUTSIDER, AccountRole.ESTUDIANTE));
        accounts.save(new UserAccount(ADMIN, AccountRole.ADMIN));

        var course = courses.save(new Course("Ciencias para el horario"));
        var first = sections.save(new SchoolSection(2026, "6", "A", "2026-1"));
        var second = sections.save(new SchoolSection(2026, "6", "A", "2026-2"));
        var own = assignments.save(new TeachingAssignment(teacher, course, first));
        var other = assignments.save(new TeachingAssignment(otherTeacher, course, second));
        enrollments.save(new StudentEnrollment(student, first));
        enrollments.save(new StudentEnrollment(outsider, second));
        ownSchedule = "/api/admin/teaching-assignments/" + own.getId() + "/schedule";
        otherSchedule = "/api/admin/teaching-assignments/" + other.getId() + "/schedule";
    }

    @Test
    void adminManagesScheduleAndEachRoleSeesItsOwnAssignments() throws Exception {
        var saved = mvc.perform(post(ownSchedule).with(account(ADMIN, true))
                        .contentType(MediaType.APPLICATION_JSON).content(slot("09:00", "10:00", "Aula 1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.period").value("2026-1"))
                .andReturn();
        Number id = JsonPath.read(saved.getResponse().getContentAsString(), "$.id");
        mvc.perform(post(otherSchedule).with(account(ADMIN, true))
                        .contentType(MediaType.APPLICATION_JSON).content(slot("09:00", "10:00", "Aula 2")))
                .andExpect(status().isCreated());
        mvc.perform(put(ownSchedule + "/{id}", id).with(account(ADMIN, true))
                        .contentType(MediaType.APPLICATION_JSON).content(slot("08:30", "09:30", "Aula 3")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room").value("Aula 3"));

        mvc.perform(get(STUDENT_SCHEDULE).with(account(STUDENT, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].room").value("Aula 3"));
        mvc.perform(get(STUDENT_SCHEDULE).with(account(OUTSIDER, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].period").value("2026-2"));
        mvc.perform(get(TEACHER_SCHEDULE).with(account(TEACHER, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].room").value("Aula 3"));

        mvc.perform(delete(otherSchedule + "/{id}", id).with(account(ADMIN, true)))
                .andExpect(status().isNotFound());
        mvc.perform(delete(ownSchedule + "/{id}", id).with(account(ADMIN, true)))
                .andExpect(status().isNoContent());
        mvc.perform(get(ownSchedule).with(account(ADMIN, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rejectsWrongRolesUnverifiedUsersAndInvalidTimes() throws Exception {
        mvc.perform(get(STUDENT_SCHEDULE)).andExpect(status().isUnauthorized());
        mvc.perform(get(STUDENT_SCHEDULE).with(account(TEACHER, true))).andExpect(status().isForbidden());
        mvc.perform(get(TEACHER_SCHEDULE).with(account(STUDENT, true))).andExpect(status().isForbidden());
        mvc.perform(get(STUDENT_SCHEDULE).with(account(STUDENT, false))).andExpect(status().isForbidden());
        mvc.perform(post(ownSchedule).with(account(TEACHER, true))
                        .contentType(MediaType.APPLICATION_JSON).content(slot("09:00", "10:00", "Aula 1")))
                .andExpect(status().isForbidden());
        mvc.perform(post(ownSchedule).with(account(ADMIN, true))
                        .contentType(MediaType.APPLICATION_JSON).content(slot("10:00", "09:00", "Aula 1")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void allowsAdjacentSlotsAndRejectsAnOverlap() throws Exception {
        mvc.perform(post(ownSchedule).with(account(ADMIN, true))
                        .contentType(MediaType.APPLICATION_JSON).content(slot("09:00", "10:00", "Aula 1")))
                .andExpect(status().isCreated());
        mvc.perform(post(ownSchedule).with(account(ADMIN, true))
                        .contentType(MediaType.APPLICATION_JSON).content(slot("10:00", "11:00", "Aula 1")))
                .andExpect(status().isCreated());
        mvc.perform(post(ownSchedule).with(account(ADMIN, true))
                        .contentType(MediaType.APPLICATION_JSON).content(slot("09:30", "10:30", "Aula 1")))
                .andExpect(status().isConflict());
    }

    private static RequestPostProcessor account(String uid, boolean verified) {
        return jwt().jwt(token -> token.subject(uid).claim("email_verified", verified));
    }

    private static String slot(String start, String end, String room) {
        return """
                {"dayOfWeek":"MONDAY","startTime":"%s","endTime":"%s","room":"%s"}
                """.formatted(start, end, room);
    }
}
