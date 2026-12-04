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

public interface IncidentRecordRepository extends JpaRepository<IncidentRecord, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<IncidentRecord> findByIdAndAssignment_Id(long id, long assignmentId);

    List<IncidentRecord> findByAssignment_IdAndDateOrderByRecordedAtDescIdDesc(long assignmentId, LocalDate date);

    Page<IncidentRecord> findAllByOrderByRecordedAtDescIdDesc(Pageable page);

    List<IncidentRecord> findByAssignment_Teacher_UidOrderByRecordedAtDescIdDesc(String teacherUid);

    @Query("""
            select incident from IncidentRecord incident
            where incident.student.uid = :studentUid
              and exists (
                  select 1 from GuardianStudentLink link
                  where link.guardian.uid = :guardianUid and link.student = incident.student
              )
            order by incident.recordedAt desc, incident.id desc
            """)
    List<IncidentRecord> findForLinkedGuardian(String guardianUid, String studentUid);

    long countByStudent_Uid(String studentUid);

    long countByAssignment_Id(long assignmentId);
}
