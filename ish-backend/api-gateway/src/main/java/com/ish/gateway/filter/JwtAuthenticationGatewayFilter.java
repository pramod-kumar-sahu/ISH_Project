package com.ish.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.security.jwt.JwtTokenClaims;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.common.security.revocation.TokenRevocationStore;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Perimeter JWT validation & claim-header injection filter for Spring Cloud Gateway.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationGatewayFilter implements GlobalFilter, Ordered {

    private static final String BEARER_PREFIX = "Bearer ";

    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh",
            "/api/v1/auth/health",
            "/api/v1/applications/health",
            "/api/v1/verifications/health",
            "/api/v1/eligibility/health",
            "/api/v1/cases/health",
            "/api/v1/payments/health",
            "/api/v1/documents/health",
            "/api/v1/analytics/health",
            "/actuator/health"
    );

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenRevocationStore tokenRevocationStore;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (HttpMethod.OPTIONS.equals(request.getMethod()) || isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return writeUnauthorized(exchange, path, "Missing or malformed Authorization Bearer token");
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        JwtTokenClaims claims;
        try {
            claims = jwtTokenProvider.parseAndValidate(token);
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Gateway rejected invalid JWT on [{}]: {}", path, ex.getMessage());
            return writeUnauthorized(exchange, path, "JWT access token is invalid or expired");
        }

        if (!JwtTokenProvider.TOKEN_TYPE_ACCESS.equals(claims.getTokenType())) {
            return writeUnauthorized(exchange, path, "Presented token is not an access token");
        }

        if (tokenRevocationStore.isTokenRevoked(claims.getJti())) {
            return writeUnauthorized(exchange, path, "JWT access token has been revoked");
        }

        String rolesHeader = claims.getRoles() != null ? String.join(",", claims.getRoles()) : "";
        String permissionsHeader = claims.getPermissions() != null ? String.join(",", claims.getPermissions()) : "";

        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id", claims.getUserUuid() != null ? claims.getUserUuid() : "")
                .header("X-User-Name", claims.getUsername() != null ? claims.getUsername() : "")
                .header("X-User-Roles", rolesHeader)
                .header("X-User-Permissions", permissionsHeader)
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    private boolean isPublicPath(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::equals)
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui");
    }

    private Mono<Void> writeUnauthorized(ServerWebExchange exchange, String path, String detail) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);

        String correlationId = exchange.getRequest().getHeaders()
                .getFirst(CorrelationIdGatewayFilter.CORRELATION_ID_HEADER);

        Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", "https://api.ish-benefits.gov/errors/unauthorized");
        problem.put("title", "Unauthorized");
        problem.put("status", 401);
        problem.put("detail", detail);
        problem.put("instance", path);
        problem.put("timestamp", Instant.now().toString());
        problem.put("correlationId", correlationId);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(problem);
        } catch (JsonProcessingException ex) {
            bytes = "{\"status\":401,\"title\":\"Unauthorized\"}".getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}
