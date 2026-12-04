package com.tasklink.backend.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog auditLog);

    Page<AuditLog> findAllByOrderByRecordedAtDescIdDesc(Pageable page);

    Page<AuditLog> findByEntityTypeAndEntityIdOrderByRecordedAtDescIdDesc(
            AuditLog.EntityType entityType, long entityId, Pageable page
    );
}
