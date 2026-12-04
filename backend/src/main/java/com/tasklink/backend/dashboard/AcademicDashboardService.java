package com.tasklink.backend.dashboard;

import com.tasklink.backend.academic.AcademicTask;
import com.tasklink.backend.academic.AcademicTaskRepository;
import com.tasklink.backend.academic.CourseRepository;
import com.tasklink.backend.academic.SchoolSectionRepository;
import com.tasklink.backend.academic.StudentEnrollmentRepository;
import com.tasklink.backend.academic.TaskSubmissionRepository;
import com.tasklink.backend.academic.TeachingAssignmentRepository;
import com.tasklink.backend.academic.material.CourseMaterialRepository;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.attendance.AttendanceRecord;
import com.tasklink.backend.attendance.AttendanceRecordRepository;
import com.tasklink.backend.attendance.IncidentRecordRepository;
import com.tasklink.backend.security.AcademicAccess;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AcademicDashboardService {

    private final AcademicAccess access;
    private final UserAccountRepository accounts;
    private final CourseRepository courses;
    private final SchoolSectionRepository sections;
    private final TeachingAssignmentRepository assignments;
    private final StudentEnrollmentRepository enrollments;
    private final AttendanceRecordRepository attendance;
    private final IncidentRecordRepository incidents;
    private final AcademicTaskRepository tasks;
    private final TaskSubmissionRepository submissions;
    private final CourseMaterialRepository materials;

    public AcademicDashboardService(
            AcademicAccess access, UserAccountRepository accounts, CourseRepository courses,
            SchoolSectionRepository sections, TeachingAssignmentRepository assignments, StudentEnrollmentRepository enrollments,
            AttendanceRecordRepository attendance, IncidentRecordRepository incidents, AcademicTaskRepository tasks,
            TaskSubmissionRepository submissions, CourseMaterialRepository materials
    ) {
        this.access = access;
        this.accounts = accounts;
        this.courses = courses;
        this.sections = sections;
        this.assignments = assignments;
        this.enrollments = enrollments;
        this.attendance = attendance;
        this.incidents = incidents;
        this.tasks = tasks;
        this.submissions = submissions;
        this.materials = materials;
    }

    public GuardianDashboard forGuardian(Jwt jwt, String studentUid) {
        access.linkedStudent(jwt, studentUid);
        var totals = AttendanceTotals.from(attendance.totalsForStudent(studentUid));
        var grades = submissions.gradeTotalsForStudent(studentUid);
        var publishedTasks = tasks.countForEnrolledStudent(studentUid, AcademicTask.Status.PUBLICADA);
        var submittedTasks = submissions.countForEnrolledStudent(studentUid, AcademicTask.Status.PUBLICADA);
        return new GuardianDashboard(
                studentUid, totals.tardanzas(), totals.faltas(), totals.justificadas(), incidents.countByStudent_Uid(studentUid),
                grades.getAverageGrade(), grades.getGradedCount(), grades.getSubmittedCount(),
                new DeliveryProgress(publishedTasks, submittedTasks, Math.max(0, publishedTasks - submittedTasks))
        );
    }

    public AdminDashboard forAdmin(Jwt jwt) {
        access.requireRole(jwt, AccountRole.ADMIN);
        var activeAccounts = new EnumMap<AccountRole, Long>(AccountRole.class);
        for (AccountRole role : AccountRole.values()) {
            activeAccounts.put(role, accounts.countByRoleAndActiveTrue(role));
        }
        return new AdminDashboard(
                activeAccounts, courses.count(), sections.count(), assignments.count(), enrollments.count(),
                tasks.countByStatus(AcademicTask.Status.PUBLICADA), submissions.count(),
                submissions.countByGradeIsNotNull(), incidents.count(), AttendanceTotals.from(attendance.totals())
        );
    }

    public TeacherDashboard forTeacher(Jwt jwt, long assignmentId) {
        var assignment = access.ownedAssignment(jwt, assignmentId);
        var grades = submissions.gradeTotalsForAssignment(assignmentId, AcademicTask.Status.PUBLICADA);
        return new TeacherDashboard(
                assignmentId, assignment.getSection().getPeriod(),
                enrollments.countBySection_IdAndStudent_RoleAndStudent_ActiveTrue(
                        assignment.getSection().getId(), AccountRole.ESTUDIANTE
                ),
                tasks.countByAssignment_IdAndStatus(assignmentId, AcademicTask.Status.PUBLICADA),
                grades.getSubmittedCount(), grades.getGradedCount(), grades.getAverageGrade(),
                AttendanceTotals.from(attendance.totalsForAssignment(assignmentId)), incidents.countByAssignment_Id(assignmentId),
                materials.countByAssignment_Id(assignmentId)
        );
    }

    public record AttendanceTotals(long presentes, long tardanzas, long faltas, long justificadas) {
        private static AttendanceTotals from(List<AttendanceRecordRepository.StatusTotal> rows) {
            var totals = new EnumMap<AttendanceRecord.Status, Long>(AttendanceRecord.Status.class);
            rows.forEach(row -> totals.put(row.getStatus(), row.getTotal()));
            return new AttendanceTotals(
                    totals.getOrDefault(AttendanceRecord.Status.PRESENTE, 0L),
                    totals.getOrDefault(AttendanceRecord.Status.TARDANZA, 0L),
                    totals.getOrDefault(AttendanceRecord.Status.FALTA, 0L),
                    totals.getOrDefault(AttendanceRecord.Status.JUSTIFICADA, 0L)
            );
        }
    }

    public record DeliveryProgress(long tareasPublicadas, long tareasEntregadas, long tareasPendientes) {}

    public record GuardianDashboard(
            String studentUid, long tardanzas, long faltas, long justificadas, long incidencias, Double promedio,
            long entregasCalificadas, long entregasRegistradas, DeliveryProgress progresoEntregas
    ) {}

    public record AdminDashboard(
            Map<AccountRole, Long> cuentasActivasPorRol, long cursos, long secciones, long asignaciones, long matriculas,
            long tareasPublicadas, long entregasRegistradas, long entregasCalificadas, long incidencias,
            AttendanceTotals asistencia
    ) {}

    public record TeacherDashboard(
            long assignmentId, String period, long estudiantesActivos, long tareasPublicadas,
            long entregasRegistradas, long entregasCalificadas, Double promedio,
            AttendanceTotals asistencia, long incidencias, long materiales
    ) {}
}
