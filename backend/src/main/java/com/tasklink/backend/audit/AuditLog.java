package com.tasklink.backend.audit;

import com.tasklink.backend.account.AccountRole;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "audit_logs", indexes = @Index(
        name = "idx_audit_target", columnList = "entity_type,entity_id"
))
public class AuditLog {

    public enum Action { EDITAR, ELIMINAR }

    public enum EntityType { TASK_SUBMISSION, ATTENDANCE_RECORD, INCIDENT_RECORD, USER_ACCOUNT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actor_uid", nullable = false, length = 128, updatable = false)
    private String actorUid;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "actor_role", nullable = false, length = 16, updatable = false)
    private AccountRole actorRole;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12, updatable = false)
    private Action action;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "entity_type", nullable = false, length = 24, updatable = false)
    private EntityType entityType;

    @Column(name = "entity_id", updatable = false)
    private Long entityId;

    @Column(name = "entity_uid", length = 128, updatable = false)
    private String entityUid;

    @Column(nullable = false, length = 1000, updatable = false)
    private String reason;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected AuditLog() {}

    public AuditLog(
            String actorUid, AccountRole actorRole, Action action, EntityType entityType, long entityId, String reason
    ) {
        this(actorUid, actorRole, action, entityType, entityId, null, reason);
    }

    public AuditLog(
            String actorUid, AccountRole actorRole, Action action, EntityType entityType, String entityUid, String reason
    ) {
        this(actorUid, actorRole, action, entityType, null, entityUid, reason);
    }

    private AuditLog(
            String actorUid,
            AccountRole actorRole,
            Action action,
            EntityType entityType,
            Long entityId,
            String entityUid,
            String reason
    ) {
        if (actorUid == null || actorUid.isBlank() || actorUid.length() > 128
                || (entityId == null && (entityUid == null || entityUid.isBlank() || entityUid.length() > 128))
                || (entityId != null && entityId <= 0)
                || (entityId != null && entityUid != null)) {
            throw new IllegalArgumentException("La auditoría requiere un usuario y una entidad válida.");
        }
        String normalized = reason == null ? "" : reason.strip();
        if (normalized.isEmpty() || normalized.length() > 1000) {
            throw new IllegalArgumentException("El motivo debe tener entre 1 y 1000 caracteres.");
        }
        this.actorUid = actorUid;
        this.actorRole = Objects.requireNonNull(actorRole);
        this.action = Objects.requireNonNull(action);
        this.entityType = Objects.requireNonNull(entityType);
        this.entityId = entityId;
        this.entityUid = entityUid;
        this.reason = normalized;
        this.recordedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getActorUid() { return actorUid; }
    public AccountRole getActorRole() { return actorRole; }
    public Action getAction() { return action; }
    public EntityType getEntityType() { return entityType; }
    public Long getEntityId() { return entityId; }
    public String getEntityUid() { return entityUid; }
    public String getReason() { return reason; }
    public Instant getRecordedAt() { return recordedAt; }
}
