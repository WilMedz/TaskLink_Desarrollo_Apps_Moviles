package com.tasklink.backend.security;

import java.time.Instant;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

public class FirebaseClaimsValidator
        implements OAuth2TokenValidator<Jwt> {

    private final String projectId;

    public FirebaseClaimsValidator(String projectId) {
        this.projectId = projectId;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (
                jwt.getAudience() == null
                        || !jwt.getAudience().contains(projectId)
        ) {
            return invalid();
        }

        String subject = jwt.getSubject();

        if (
                subject == null
                        || subject.isBlank()
                        || subject.length() > 128
        ) {
            return invalid();
        }

        Instant issuedAt = jwt.getIssuedAt();
        Instant expiresAt = jwt.getExpiresAt();
        Instant latestAllowedTime = Instant.now().plusSeconds(60);

        if (
                issuedAt == null
                        || expiresAt == null
                        || issuedAt.isAfter(latestAllowedTime)
                        || !expiresAt.isAfter(issuedAt)
        ) {
            return invalid();
        }

        Object authTime = jwt.getClaims().get("auth_time");

        if (!(authTime instanceof Number)) {
            return invalid();
        }

        long authenticationTime = ((Number) authTime).longValue();

        if (
                authenticationTime < 0
                        || authenticationTime
                        > latestAllowedTime.getEpochSecond()
        ) {
            return invalid();
        }

        return OAuth2TokenValidatorResult.success();
    }

    private OAuth2TokenValidatorResult invalid() {
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        "El token no es válido para este proyecto Firebase.",
                        null
                )
        );
    }
}