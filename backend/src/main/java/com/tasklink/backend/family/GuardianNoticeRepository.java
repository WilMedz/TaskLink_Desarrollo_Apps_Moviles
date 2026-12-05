package com.tasklink.backend.family;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface GuardianNoticeRepository extends JpaRepository<GuardianNotice, Long> {

    @Query("""
            select notice from GuardianNotice notice
            where notice.guardian.uid = :guardianUid
              and exists (
                  select 1 from GuardianStudentLink link
                  where link.guardian = notice.guardian and link.student = notice.student
                    and link.student.active = true
                    and link.student.role = com.tasklink.backend.account.AccountRole.ESTUDIANTE
              )
            order by notice.sentAt desc, notice.id desc
            """)
    Page<GuardianNotice> findForGuardian(String guardianUid, Pageable page);

    List<GuardianNotice> findByAssignment_IdOrderBySentAtDescIdDesc(long assignmentId);

    @Query("""
            select notice from GuardianNotice notice
            where notice.id = :id and notice.guardian.uid = :guardianUid
              and exists (
                  select 1 from GuardianStudentLink link
                  where link.guardian = notice.guardian and link.student = notice.student
                    and link.student.active = true
                    and link.student.role = com.tasklink.backend.account.AccountRole.ESTUDIANTE
              )
            """)
    Optional<GuardianNotice> findForGuardianById(long id, String guardianUid);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update GuardianNotice notice
            set notice.readAt = coalesce(notice.readAt, :repliedAt),
                notice.guardianReply = coalesce(notice.guardianReply, :guardianReply),
                notice.repliedAt = coalesce(notice.repliedAt, :repliedAt)
            where notice.id = :id and notice.guardian.uid = :guardianUid
              and (notice.readAt is null or notice.guardianReply is null)
              and exists (
                  select 1 from GuardianStudentLink link
                  where link.guardian = notice.guardian and link.student = notice.student
                    and link.student.active = true
                    and link.student.role = com.tasklink.backend.account.AccountRole.ESTUDIANTE
              )
            """)
    int reply(long id, String guardianUid, String guardianReply, Instant repliedAt);
}
