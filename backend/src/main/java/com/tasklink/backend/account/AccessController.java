package com.tasklink.backend.account;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AccessController {

    private final List<Map.Entry<String, String>> accounts;

    public AccessController(
            @Value("${app.access.admin-uid:}") String adminUid,
            @Value("${app.access.docente-uid:}") String docenteUid,
            @Value("${app.access.estudiante-uid:}") String estudianteUid,
            @Value("${app.access.tutor-uid:}") String tutorUid
    ) {
        accounts = List.of(
                Map.entry(adminUid.trim(), "ADMIN"),
                Map.entry(docenteUid.trim(), "DOCENTE"),
                Map.entry(estudianteUid.trim(), "ESTUDIANTE"),
                Map.entry(tutorUid.trim(), "TUTOR")
        );
    }

    @GetMapping("/api/access")
    public AccessResponse access(
            @AuthenticationPrincipal Jwt jwt
    ) {
        boolean emailVerified = Boolean.TRUE.equals(
                jwt.getClaimAsBoolean("email_verified")
        );

        if (!emailVerified) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El correo debe estar verificado."
            );
        }

        String uid = jwt.getSubject();

        List<String> roles = accounts.stream()
                .filter(account -> !account.getKey().isBlank())
                .filter(account -> account.getKey().equals(uid))
                .map(Map.Entry::getValue)
                .toList();

        if (roles.size() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La cuenta no tiene una asignación de rol válida."
            );
        }

        return new AccessResponse(
                uid,
                roles.get(0),
                true
        );
    }

    public record AccessResponse(
            String uid,
            String rol,
            boolean emailVerified
    ) {
    }
}