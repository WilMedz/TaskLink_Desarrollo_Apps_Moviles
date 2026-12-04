package com.tasklink.backend.academic;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;

import java.time.LocalDate;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
@ConditionalOnProperty(
        name = {"app.access.bootstrap-enabled", "app.demo.enabled"},
        havingValue = "true"
)
public class DemoAcademicData implements ApplicationRunner {

    private static final String COURSE = "Ciencia y Tecnología (prueba)";
    private static final String GRADE = "4";
    private static final String SECTION = "B (prueba)";
    private static final String TASK = "Investigar el ciclo del agua (prueba)";

    private final UserAccountRepository accounts;
    private final CourseRepository courses;
    private final SchoolSectionRepository sections;
    private final TeachingAssignmentRepository assignments;
    private final StudentEnrollmentRepository enrollments;
    private final AcademicTaskRepository tasks;
    private final String teacherUid;
    private final String studentUid;

    public DemoAcademicData(
            UserAccountRepository accounts,
            CourseRepository courses,
            SchoolSectionRepository sections,
            TeachingAssignmentRepository assignments,
            StudentEnrollmentRepository enrollments,
            AcademicTaskRepository tasks,
            @Value("${app.access.docente-uid:}") String teacherUid,
            @Value("${app.access.estudiante-uid:}") String studentUid
    ) {
        this.accounts = accounts;
        this.courses = courses;
        this.sections = sections;
        this.assignments = assignments;
        this.enrollments = enrollments;
        this.tasks = tasks;
        this.teacherUid = teacherUid.trim();
        this.studentUid = studentUid.trim();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        UserAccount teacher = activeAccount(teacherUid, AccountRole.DOCENTE);
        UserAccount student = activeAccount(studentUid, AccountRole.ESTUDIANTE);
        nameAccount(teacher, "Marcos Rivas (prueba)");
        nameAccount(student, "Lucía Torres (prueba)");

        LocalDate today = LocalDate.now();
        int year = today.getYear();
        Course course = courses.findByNameKey(COURSE.toLowerCase(Locale.ROOT))
                .orElseGet(() -> courses.save(new Course(COURSE)));
        SchoolSection section = sections
                .findBySchoolYearAndPeriodAndGradeKeyAndNameKey(
                        year, Integer.toString(year), GRADE, SECTION.toLowerCase(Locale.ROOT)
                )
                .orElseGet(() -> sections.save(new SchoolSection(year, GRADE, SECTION)));

        TeachingAssignment assignment = assignments.findByTeacherAndCourseAndSection(teacher, course, section)
                .orElseGet(() -> assignments.save(new TeachingAssignment(teacher, course, section)));
        if (!enrollments.existsByStudentAndSection(student, section)) {
            enrollments.save(new StudentEnrollment(student, section));
        }
        if (!tasks.existsByAssignmentAndTitle(assignment, TASK)) {
            tasks.save(new AcademicTask(
                    assignment,
                    TASK,
                    "Describe la evaporación, la condensación y la precipitación. "
                            + "Adjunta una foto o un PDF de tu esquema.",
                    today.plusDays(7)
            ));
        }
    }

    private UserAccount activeAccount(String uid, AccountRole role) {
        return accounts.findByUidForUpdate(uid)
                .filter(account -> account.isActive() && account.getRole() == role)
                .orElseThrow(() -> new IllegalStateException(
                        "Para cargar datos de prueba, configura el UID de una cuenta activa de tipo " + role + "."
                ));
    }

    private void nameAccount(UserAccount account, String name) {
        if (account.getDisplayName() == null || account.getDisplayName().isBlank()) {
            account.setDisplayName(name);
        }
    }
}
