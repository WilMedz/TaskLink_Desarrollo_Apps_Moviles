package com.tasklink.backend.account;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.tasklink.backend.audit.AuditLog;
import com.tasklink.backend.audit.AuditTrail;
import com.tasklink.backend.push.AcademicNotifications;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
public class AccountManagementService {

    private final UserAccountRepository repository;
    private final AcademicNotifications notifications;
    private final AccountRelationshipCleanupService relationshipCleanup;
    private final AuditTrail audit;
    private final ObjectProvider<FirebaseApp> firebase;

    public AccountManagementService(
            UserAccountRepository repository,
            AcademicNotifications notifications,
            AccountRelationshipCleanupService relationshipCleanup,
            AuditTrail audit,
            ObjectProvider<FirebaseApp> firebase
    ) {
        this.repository = repository;
        this.notifications = notifications;
        this.relationshipCleanup = relationshipCleanup;
        this.audit = audit;
        this.firebase = firebase;
    }

    @Transactional
    public UserAccount updateAccount(
            Jwt jwt,
            String targetUid,
            AccountRole role,
            boolean active,
            String displayName,
            String reason
    ) {
        UserAccount administrator = requireAdministrator(jwt);
        String actorUid = administrator.getUid();

        if (
                targetUid == null
                        || targetUid.isBlank()
                        || targetUid.length() > 128
                        || role == null
        ) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos de la cuenta no son válidos."
            );
        }

        if (actorUid.equals(targetUid) && (role != AccountRole.ADMIN || !active)) {
            throw forbidden(
                    "No puedes modificar tu propio rol ni estado."
            );
        }

        UserAccount target = repository
                .findByUidForUpdate(targetUid)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "La cuenta no existe en TaskLink."
                        )
                );

        String updatedName = displayName == null || displayName.isBlank()
                ? target.getDisplayName()
                : displayName.strip();
        boolean changed = target.getRole() != role
                || target.isActive() != active
                || !Objects.equals(target.getDisplayName(), updatedName);

        if (target.getRole() != role || (target.isActive() && !active)) {
            notifications.unregisterAll(targetUid);
        }
        if (updatedName != null) {
            target.setDisplayName(updatedName);
        }
        target.setRole(role);
        target.setActive(active);

        repository.flush();
        if (changed) {
            audit.record(
                    administrator,
                    AuditLog.Action.EDITAR,
                    AuditLog.EntityType.USER_ACCOUNT,
                    targetUid,
                    auditReason(reason, "Actualización administrativa de cuenta.")
            );
        }

        return target;
    }

    @Transactional
    public void deleteAccount(Jwt jwt, String targetUid, String reason) {
        UserAccount administrator = requireAdministrator(jwt);
        if (targetUid == null || targetUid.isBlank() || targetUid.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El UID de la cuenta no es válido.");
        }
        if (administrator.getUid().equals(targetUid)) {
            throw forbidden("No puedes eliminar tu propia cuenta.");
        }

        UserAccount target = repository.findByUidForUpdate(targetUid)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La cuenta no existe en TaskLink."
                ));

        relationshipCleanup.deleteFor(targetUid);
        repository.delete(target);
        try {
            repository.flush();
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar la cuenta porque tiene información académica vinculada. Desactívala en su lugar.",
                    error
            );
        }

        deleteFirebaseAccount(targetUid);
        audit.record(
                administrator,
                AuditLog.Action.ELIMINAR,
                AuditLog.EntityType.USER_ACCOUNT,
                targetUid,
                AuditTrail.requireReason(reason)
        );
    }

    private UserAccount requireAdministrator(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw forbidden("La cuenta no está autorizada.");
        }
        return repository.findByUidForUpdate(jwt.getSubject())
                .filter(account -> account.isActive() && account.getRole() == AccountRole.ADMIN)
                .orElseThrow(() -> forbidden("Se requiere una cuenta administradora activa."));
    }

    private void deleteFirebaseAccount(String uid) {
        FirebaseApp app = firebase.getIfAvailable();
        if (app == null) return;
        try {
            FirebaseAuth.getInstance(app).deleteUser(uid);
        } catch (FirebaseAuthException error) {
            if (error.getAuthErrorCode() != AuthErrorCode.USER_NOT_FOUND) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Firebase no pudo eliminar la cuenta; no se completó el cambio en TaskLink.",
                        error
                );
            }
        }
    }

    private static String auditReason(String reason, String fallback) {
        return reason == null || reason.isBlank() ? fallback : AuditTrail.requireReason(reason);
    }

    private ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                message
        );
    }
}