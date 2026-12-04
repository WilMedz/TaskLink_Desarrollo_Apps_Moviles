package com.tasklink.backend.academic.schedule;

import com.tasklink.backend.academic.TeachingAssignment;
import com.tasklink.backend.academic.TeachingAssignmentRepository;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccountRepository;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ClassScheduleService {

    private final ClassScheduleRepository schedules;
    private final TeachingAssignmentRepository assignments;
    private final UserAccountRepository accounts;

    public ClassScheduleService(
            ClassScheduleRepository schedules,
            TeachingAssignmentRepository assignments,
            UserAccountRepository accounts
    ) {
        this.schedules = schedules;
        this.assignments = assignments;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public List<Slot> listForAssignment(long assignmentId) {
        if (!assignments.existsById(assignmentId)) {
            throw assignmentNotFound();
        }
        return toSlots(schedules.findByAssignment_Id(assignmentId));
    }

    @Transactional(readOnly = true)
    public List<Slot> listForTeacher(Jwt jwt) {
        requireRole(jwt, AccountRole.DOCENTE);
        return toSlots(schedules.findByAssignment_Teacher_Uid(jwt.getSubject()));
    }

    @Transactional(readOnly = true)
    public List<Slot> listForStudent(Jwt jwt) {
        requireRole(jwt, AccountRole.ESTUDIANTE);
        return toSlots(schedules.findForEnrolledStudent(jwt.getSubject()));
    }

    @Transactional
    public Slot create(long assignmentId, DayOfWeek day, LocalTime start, LocalTime end, String room) {
        ClassSchedule schedule = new ClassSchedule(lockAssignment(assignmentId), day, start, end, room);
        requireAvailable(schedule, schedules.findByAssignment_Id(assignmentId), null);
        return toSlot(schedules.saveAndFlush(schedule));
    }

    @Transactional
    public Slot update(long assignmentId, long slotId, DayOfWeek day, LocalTime start, LocalTime end, String room) {
        TeachingAssignment assignment = lockAssignment(assignmentId);
        ClassSchedule schedule = findSlot(assignmentId, slotId);
        ClassSchedule candidate = new ClassSchedule(assignment, day, start, end, room);
        requireAvailable(candidate, schedules.findByAssignment_Id(assignmentId), slotId);
        schedule.changeSlot(day, start, end, room);
        return toSlot(schedule);
    }

    @Transactional
    public void delete(long assignmentId, long slotId) {
        lockAssignment(assignmentId);
        schedules.delete(findSlot(assignmentId, slotId));
    }

    private ClassSchedule findSlot(long assignmentId, long slotId) {
        return schedules.findByIdAndAssignment_Id(slotId, assignmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El horario no existe."));
    }

    private TeachingAssignment lockAssignment(long assignmentId) {
        return assignments.findByIdForScheduleUpdate(assignmentId).orElseThrow(ClassScheduleService::assignmentNotFound);
    }

    private static ResponseStatusException assignmentNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "La asignación no existe.");
    }

    private void requireAvailable(ClassSchedule candidate, List<ClassSchedule> existing, Long updatedSlotId) {
        boolean overlaps = existing.stream()
                .filter(slot -> !Objects.equals(slot.getId(), updatedSlotId))
                .filter(slot -> slot.getDayOfWeek() == candidate.getDayOfWeek())
                .anyMatch(slot -> slot.getStartTime().isBefore(candidate.getEndTime())
                        && candidate.getStartTime().isBefore(slot.getEndTime()));
        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya hay un horario de esta asignación en ese rango.");
        }
    }

    private void requireRole(Jwt jwt, AccountRole role) {
        if (!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                || accounts.findById(jwt.getSubject())
                        .filter(account -> account.isActive() && account.getRole() == role)
                        .isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cuenta no tiene acceso a este horario.");
        }
    }

    private static List<Slot> toSlots(List<ClassSchedule> schedules) {
        return schedules.stream()
                .sorted(Comparator.comparing(ClassSchedule::getDayOfWeek)
                        .thenComparing(ClassSchedule::getStartTime)
                        .thenComparing(ClassSchedule::getId))
                .map(ClassScheduleService::toSlot)
                .toList();
    }

    private static Slot toSlot(ClassSchedule schedule) {
        var assignment = schedule.getAssignment();
        var section = assignment.getSection();
        return new Slot(
                schedule.getId(), assignment.getId(), assignment.getCourse().getName(), section.getId(),
                section.getGrade(), section.getName(), section.getSchoolYear(), section.getPeriod(),
                schedule.getDayOfWeek(), schedule.getStartTime(), schedule.getEndTime(), schedule.getRoom()
        );
    }

    public record Slot(
            Long id, Long assignmentId, String courseName, Long sectionId, String grade, String sectionName,
            int schoolYear, String period, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, String room
    ) {}
}
