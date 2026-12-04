package com.tasklink.backend.attendance;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AbsenceJustificationRepository extends JpaRepository<AbsenceJustification, Long> {

    Optional<AbsenceJustification> findByIdAndAttendance_Assignment_Teacher_Uid(long id, String teacherUid);

    Optional<AbsenceJustification> findByAttendance_Id(long attendanceId);

    Optional<AbsenceJustification> findByAttendance_IdAndAttendance_Assignment_Id(long attendanceId, long assignmentId);

    @Query("""
            select justification.id as id, attendance.id as attendanceId,
                   justification.submittedAt as submittedAt, justification.evidence.fileName as fileName
            from AbsenceJustification justification
            join justification.attendance attendance
            where attendance.assignment.teacher.uid = :teacherUid and justification.approvedAt is null
            order by justification.submittedAt desc, justification.id desc
            """)
    List<PendingSummary> pendingForTeacher(String teacherUid);

    @Query("""
            select justification.id as id, attendance.id as attendanceId,
                   justification.submittedAt as submittedAt, justification.evidence.fileName as fileName
            from AbsenceJustification justification
            join justification.attendance attendance
            where attendance.assignment.id = :assignmentId and attendance.status = :status
            order by justification.submittedAt desc, justification.id desc
            """)
    List<PendingSummary> pendingForAssignment(long assignmentId, AttendanceRecord.Status status);

    interface PendingSummary {
        Long getId();
        Long getAttendanceId();
        Instant getSubmittedAt();
        String getFileName();
    }
}
