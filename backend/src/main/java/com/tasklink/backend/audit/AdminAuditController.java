package com.tasklink.backend.audit;

import com.tasklink.backend.api.ApiPage;
import java.time.Instant;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("@accountAuthorization.isAdmin(authentication)")
public class AdminAuditController {

    private final AuditLogRepository audits;

    public AdminAuditController(AuditLogRepository audits) {
        this.audits = audits;
    }

    @GetMapping("/api/admin/audit-logs")
    public ApiPage<Entry> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size
    ) {
        return ApiPage.from(audits.findAllByOrderByRecordedAtDescIdDesc(ApiPage.request(page, size))
                .map(log -> new Entry(
                        log.getId(), log.getActorUid(), log.getActorRole().name(), log.getAction().name(),
                        log.getEntityType().name(), log.getEntityId(), log.getEntityUid(),
                        log.getReason(), log.getRecordedAt()
                )));
    }

    public record Entry(
            Long id, String actorUid, String actorRole, String action, String entityType,
            Long entityId, String entityUid, String reason, Instant recordedAt
    ) {}
}
