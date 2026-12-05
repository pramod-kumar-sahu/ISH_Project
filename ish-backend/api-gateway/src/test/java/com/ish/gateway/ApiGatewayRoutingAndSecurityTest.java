package com.ish.gateway;

import com.ish.common.security.jwt.JwtTokenClaims;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.common.security.revocation.TokenRevocationStore;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApiGatewayRoutingAndSecurityTest {

    private static HttpServer mockAuthBackend;
    private static final AtomicReference<String> capturedUserId = new AtomicReference<>();
    private static final AtomicReference<String> capturedUserRoles = new AtomicReference<>();
    private static final AtomicReference<String> capturedCorrelationId = new AtomicReference<>();

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private TokenRevocationStore tokenRevocationStore;

    @BeforeAll
    static void startMockDownstream() throws IOException {
        mockAuthBackend = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        mockAuthBackend.createContext("/api/v1/", exchange -> {
            capturedUserId.set(exchange.getRequestHeaders().getFirst("X-User-Id"));
            capturedUserRoles.set(exchange.getRequestHeaders().getFirst("X-User-Roles"));
            capturedCorrelationId.set(exchange.getRequestHeaders().getFirst("X-Correlation-Id"));

            byte[] response = "{\"status\":\"OK\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        });
        mockAuthBackend.start();
    }

    @AfterAll
    static void stopMockDownstream() {
        if (mockAuthBackend != null) {
            mockAuthBackend.stop(0);
        }
    }

    @DynamicPropertySource
    static void registerDynamicRoutes(DynamicPropertyRegistry registry) {
        registry.add("ish.routes.auth-service-uri",
                () -> "http://127.0.0.1:" + mockAuthBackend.getAddress().getPort());
    }

    @Test
    void publicAuthHealthRoutePassesWithoutJwtAndAddsCorrelationId() {
        webTestClient.get()
                .uri("/api/v1/auth/health")
                .header("X-Correlation-Id", "gw-corr-001")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Correlation-Id", "gw-corr-001")
                .expectBody()
                .jsonPath("$.status").isEqualTo("OK");

        assertEquals("gw-corr-001", capturedCorrelationId.get());
    }

    @Test
    void protectedRouteWithoutTokenReturns401Rfc7807() {
        webTestClient.get()
                .uri("/api/v1/users/me")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.title").isEqualTo("Unauthorized");
    }

    @Test
    void protectedRouteWithValidJwtForwardsUserHeadersAndRejectsAfterRevocation() {
        String token = jwtTokenProvider.generateAccessToken(
                "uuid-admin-99", "sys.admin", "admin@ish.test",
                List.of("ROLE_SYS_ADMIN"), List.of("USER_ADMIN"));

        webTestClient.get()
                .uri("/api/v1/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Correlation-Id");

        assertEquals("uuid-admin-99", capturedUserId.get());
        assertEquals("ROLE_SYS_ADMIN", capturedUserRoles.get());
        assertNotNull(capturedCorrelationId.get());

        // Revoke token and verify immediate gateway rejection
        JwtTokenClaims claims = jwtTokenProvider.parseAndValidate(token);
        tokenRevocationStore.revokeToken(claims.getJti(), Duration.ofMinutes(5));

        webTestClient.get()
                .uri("/api/v1/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
