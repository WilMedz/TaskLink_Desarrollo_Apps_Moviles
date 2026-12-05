package com.tasklink.backend.attendance;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    Optional<AttendanceRecord> findByAssignment_IdAndStudent_UidAndDate(
            long assignmentId, String studentUid, LocalDate date
    );

    List<AttendanceRecord> findByAssignment_IdAndDateOrderByIdAsc(long assignmentId, LocalDate date);

    Page<AttendanceRecord> findByStudent_UidOrderByDateDescIdDesc(String studentUid, Pageable page);

    Page<AttendanceRecord> findByStudent_UidAndStatusInOrderByDateDescIdDesc(
            String studentUid, List<AttendanceRecord.Status> status, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AttendanceRecord> findByIdAndAssignment_Id(long id, long assignmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select attendance from AttendanceRecord attendance
            where attendance.id = :attendanceId and exists (
                select 1 from GuardianStudentLink link
                where link.guardian.uid = :guardianUid and link.student = attendance.student
            )
            """)
    Optional<AttendanceRecord> lockForGuardian(long attendanceId, String guardianUid);

    @Query("""
            select attendance.status as status, count(attendance) as total
            from AttendanceRecord attendance
            where attendance.student.uid = :studentUid
            group by attendance.status
            """)
    List<StatusTotal> totalsForStudent(String studentUid);

    @Query("""
            select attendance.status as status, count(attendance) as total
            from AttendanceRecord attendance where attendance.assignment.id = :assignmentId
            group by attendance.status
            """)
    List<StatusTotal> totalsForAssignment(long assignmentId);

    @Query("""
            select attendance.status as status, count(attendance) as total
            from AttendanceRecord attendance group by attendance.status
            """)
    List<StatusTotal> totals();

    interface StatusTotal {
        AttendanceRecord.Status getStatus();
        long getTotal();
    }
}
