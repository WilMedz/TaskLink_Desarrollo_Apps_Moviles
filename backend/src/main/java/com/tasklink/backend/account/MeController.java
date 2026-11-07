package com.tasklink.backend.account;

import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeController {

    @GetMapping("/api/me")
    public Map<String, Object> me(
            @AuthenticationPrincipal Jwt jwt
    ) {
        boolean emailVerified = Boolean.TRUE.equals(
                jwt.getClaimAsBoolean("email_verified")
        );

        return Map.of(
                "uid", jwt.getSubject(),
                "emailVerified", emailVerified
        );
    }
}