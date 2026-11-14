package com.tasklink.backend;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:firebase-access-tests",
                "spring.jpa.hibernate.ddl-auto=create-drop"
        }
)
class FirebaseAccessTest {

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void meWithoutTokenReturns401() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(url("/api/me"))
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(401, response.statusCode());
    }

    @Test
    void meWithRejectedTokenReturns401() throws Exception {
        when(jwtDecoder.decode("rejected-token"))
                .thenThrow(
                        new BadJwtException("Token rechazado en la prueba")
                );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(url("/api/me"))
                .header(
                        "Authorization",
                        "Bearer rejected-token"
                )
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(401, response.statusCode());
    }

    @Test
    void meWithAcceptedIdentityReturnsItsUid() throws Exception {
        Instant now = Instant.now();

        Jwt jwt = Jwt.withTokenValue("accepted-test-token")
                .header("alg", "RS256")
                .subject("test-user-uid")
                .issuer(
                        "https://securetoken.google.com/tasklink-b1b9e"
                )
                .audience(List.of("tasklink-b1b9e"))
                .issuedAt(now.minusSeconds(30))
                .expiresAt(now.plusSeconds(300))
                .claim(
                        "auth_time",
                        now.minusSeconds(30).getEpochSecond()
                )
                .claim("email_verified", true)
                .build();

        when(jwtDecoder.decode("accepted-test-token"))
                .thenReturn(jwt);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(url("/api/me"))
                .header(
                        "Authorization",
                        "Bearer accepted-test-token"
                )
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("test-user-uid"));
        assertTrue(response.body().contains("\"emailVerified\":true"));
    }

    private URI url(String path) {
        return URI.create(
                "http://localhost:" + port + path
        );
    }
}