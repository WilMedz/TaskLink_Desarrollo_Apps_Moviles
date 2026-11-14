package com.tasklink.backend.account;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AccessController {

    private final UserAccountRepository repository;

    public AccessController(UserAccountRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/access")
    public AccessResponse access(
            @AuthenticationPrincipal Jwt jwt
    ) {
        boolean emailVerified = Boolean.TRUE.equals(
                jwt.getClaimAsBoolean("email_verified")
        );

        if (!emailVerified) {
            throw forbidden("El correo debe estar verificado.");
        }

        UserAccount account = repository.findById(jwt.getSubject())
                .orElseThrow(() ->
                        forbidden("La cuenta no tiene un rol asignado.")
                );

        if (!account.isActive()) {
            throw forbidden("La cuenta está desactivada.");
        }

        return new AccessResponse(
                account.getUid(),
                account.getRole().name(),
                true
        );
    }

    private ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                message
        );
    }

    public record AccessResponse(
            String uid,
            String rol,
            boolean emailVerified
    ) {
    }
}