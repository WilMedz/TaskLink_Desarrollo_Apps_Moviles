package com.tasklink.backend.audit;

import com.tasklink.backend.account.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuditTrail {

    private final AuditLogRepository audits;

    public AuditTrail(AuditLogRepository audits) {
        this.audits = audits;
    }

    public static String requireReason(String reason) {
        if (reason == null || reason.isBlank() || reason.strip().length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo reason debe tener entre 1 y 1000 caracteres.");
        }
        return reason.strip();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UserAccount actor, AuditLog.Action action, AuditLog.EntityType type, long id, String reason) {
        audits.save(new AuditLog(actor.getUid(), actor.getRole(), action, type, id, requireReason(reason)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UserAccount actor, AuditLog.Action action, AuditLog.EntityType type, String uid, String reason) {
        audits.save(new AuditLog(actor.getUid(), actor.getRole(), action, type, uid, requireReason(reason)));
    }
}
