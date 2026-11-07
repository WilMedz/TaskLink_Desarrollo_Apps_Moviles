package com.tasklink.backend;

import java.time.Instant;
import java.util.List;

import com.tasklink.backend.security.FirebaseJwtConfig;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FirebaseTokenValidationTest {

    private static final String PROJECT_ID = "tasklink-b1b9e";

    private final OAuth2TokenValidator<Jwt> validator =
            new FirebaseJwtConfig()
                    .firebaseTokenValidator(PROJECT_ID);

    private Jwt.Builder validToken() {
        Instant now = Instant.now();

        return Jwt.withTokenValue("token-simulado")
                .header("alg", "RS256")
                .issuer(
                        "https://securetoken.google.com/" + PROJECT_ID
                )
                .audience(List.of(PROJECT_ID))
                .subject("test-user-uid")
                .issuedAt(now.minusSeconds(60))
                .expiresAt(now.plusSeconds(300))
                .claim(
                        "auth_time",
                        now.minusSeconds(60).getEpochSecond()
                )
                .claim("email_verified", true);
    }

    @Test
    void validClaimsAreAccepted() {
        Jwt jwt = validToken().build();

        assertFalse(
                validator.validate(jwt).hasErrors()
        );
    }

    @Test
    void anotherProjectIsRejected() {
        Jwt jwt = validToken()
                .audience(List.of("another-project"))
                .build();

        assertTrue(
                validator.validate(jwt).hasErrors()
        );
    }

    @Test
    void anotherIssuerIsRejected() {
        Jwt jwt = validToken()
                .issuer(
                        "https://securetoken.google.com/another-project"
                )
                .build();

        assertTrue(
                validator.validate(jwt).hasErrors()
        );
    }

    @Test
    void expiredTokenIsRejected() {
        Instant now = Instant.now();

        Jwt jwt = validToken()
                .issuedAt(now.minusSeconds(7200))
                .expiresAt(now.minusSeconds(3600))
                .claim(
                        "auth_time",
                        now.minusSeconds(7200).getEpochSecond()
                )
                .build();

        assertTrue(
                validator.validate(jwt).hasErrors()
        );
    }

    @Test
    void missingSubjectIsRejected() {
        Jwt jwt = validToken()
                .claims(claims -> claims.remove("sub"))
                .build();

        assertTrue(
                validator.validate(jwt).hasErrors()
        );
    }

    @Test
    void missingExpirationIsRejected() {
        Jwt jwt = validToken()
                .claims(claims -> claims.remove("exp"))
                .build();

        assertTrue(
                validator.validate(jwt).hasErrors()
        );
    }

    @Test
    void futureIssuedAtIsRejected() {
        Instant now = Instant.now();

        Jwt jwt = validToken()
                .issuedAt(now.plusSeconds(600))
                .expiresAt(now.plusSeconds(1200))
                .build();

        assertTrue(
                validator.validate(jwt).hasErrors()
        );
    }

    @Test
    void missingAuthenticationTimeIsRejected() {
        Jwt jwt = validToken()
                .claims(claims -> claims.remove("auth_time"))
                .build();

        assertTrue(
                validator.validate(jwt).hasErrors()
        );
    }

    @Test
    void futureAuthenticationTimeIsRejected() {
        Jwt jwt = validToken()
                .claim(
                        "auth_time",
                        Instant.now().plusSeconds(600).getEpochSecond()
                )
                .build();

        assertTrue(
                validator.validate(jwt).hasErrors()
        );
    }
}