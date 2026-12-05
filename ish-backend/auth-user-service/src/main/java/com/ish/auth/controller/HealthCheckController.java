package com.ish.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Foundational health verification controller for auth-user-service.
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Health Check", description = "Foundational verification endpoints")
public class HealthCheckController {

    @Value("${spring.application.name:auth-user-service}")
    private String applicationName;

    @Value("${spring.profiles.active:default}")
    private String activeProfile;

    @GetMapping("/health")
    @Operation(summary = "Service Health Status", description = "Returns operational telemetry and active profile")
    public ResponseEntity<Map<String, Object>> checkHealth(HttpServletRequest request) {
        String correlationId = request.getHeader("X-Correlation-Id");
        if (correlationId == null || correlationId.trim().isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }

        Map<String, Object> healthInfo = new HashMap<>();
        healthInfo.put("status", "UP");
        healthInfo.put("service", applicationName);
        healthInfo.put("activeProfile", activeProfile);
        healthInfo.put("version", "1.0.0-SNAPSHOT");
        healthInfo.put("timestamp", Instant.now().toString());
        healthInfo.put("correlationId", correlationId);

        return ResponseEntity.ok(healthInfo);
    }
}
