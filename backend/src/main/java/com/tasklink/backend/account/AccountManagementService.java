package com.tasklink.backend.account;

import com.tasklink.backend.push.AcademicNotifications;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountManagementService {

    private final UserAccountRepository repository;

    private final AcademicNotifications notifications;

    public AccountManagementService(UserAccountRepository repository, AcademicNotifications notifications) {
        this.repository = repository;
        this.notifications = notifications;
    }

    @Transactional
    public UserAccount updateAccount(
            Jwt jwt,
            String targetUid,
            AccountRole role,
            boolean active,
            String displayName
    ) {
        if (
                jwt == null
                        || !Boolean.TRUE.equals(
                        jwt.getClaimAsBoolean("email_verified")
                )
        ) {
            throw forbidden("La cuenta no está autorizada.");
        }

        String actorUid = jwt.getSubject();

        // Bloquea y vuelve a comprobar al administrador.
        UserAccount administrator = repository
                .findByUidForUpdate(actorUid)
                .orElseThrow(() ->
                        forbidden("La cuenta no está autorizada.")
                );

        if (
                !administrator.isActive()
                        || administrator.getRole() != AccountRole.ADMIN
        ) {
            throw forbidden("Se requiere una cuenta administradora activa.");
        }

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

        if (actorUid.equals(targetUid)) {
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

        if (target.getRole() != role || (target.isActive() && !active)) {
            notifications.unregisterAll(targetUid);
        }
        if (displayName != null && !displayName.isBlank()) {
            target.setDisplayName(displayName.strip());
        }
        target.setRole(role);
        target.setActive(active);

        repository.flush();

        return target;
    }

    private ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                message
        );
    }
}