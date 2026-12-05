package com.ish.auth;

import com.ish.auth.controller.HealthCheckController;
import com.ish.common.dto.error.FieldErrorItem;
import com.ish.common.dto.error.ProblemDetailResponse;
import com.ish.common.events.BaseDomainEvent;
import com.ish.common.events.EventTopics;
import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.GlobalExceptionHandler;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.common.security.crypto.AesGcmAttributeConverter;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sprint 0 Architectural Foundation Verification Test Suite.
 * Validates core exception models, AES-GCM encryption, Kafka event envelopes, and DTO contracts.
 */
class Sprint0FoundationVerificationTest {

    private static final String TEST_AES_KEY = "TEST_ONLY_32_BYTE_AES256_KEY_001";

    @Test
    @DisplayName("RFC 7807 ProblemDetailResponse & FieldErrorItem contract")
    void testProblemDetailResponseRfc7807() {
        FieldErrorItem fieldError = FieldErrorItem.builder()
                .field("grossMonthlyIncome")
                .rejectedValue(-500.0)
                .message("Gross monthly income cannot be negative")
                .build();

        ProblemDetailResponse response = ProblemDetailResponse.builder()
                .type("https://api.ish-benefits.gov/errors/validation-failed")
                .title("Validation Failed")
                .status(400)
                .detail("Payload failed statutory schema constraints")
                .instance("/api/v1/applications/APP-2026-98124/incomes")
                .timestamp(Instant.now())
                .correlationId("test-correlation-uuid-9901")
                .fieldErrors(List.of(fieldError))
                .build();

        assertNotNull(response.getCorrelationId(), "Correlation ID must not be null");
        assertEquals(400, response.getStatus(), "Status must be 400");
        assertEquals(1, response.getFieldErrors().size(), "Field error count must match");
        assertEquals("grossMonthlyIncome", response.getFieldErrors().get(0).getField(), "Field name must match");
    }

    @Test
    @DisplayName("AES-256-GCM transparent encryption, decryption, and missing key validation")
    void testAesGcmEncryptionDecryption() {
        AesGcmAttributeConverter converter = new AesGcmAttributeConverter(TEST_AES_KEY);
        String syntheticSsn = "999-12-4455";

        String cipherText = converter.convertToDatabaseColumn(syntheticSsn);
        assertNotNull(cipherText, "Ciphertext must not be null");
        assertNotEquals(syntheticSsn, cipherText, "Ciphertext must not match plaintext");

        String decrypted = converter.convertToEntityAttribute(cipherText);
        assertEquals(syntheticSsn, decrypted, "Decrypted text must match original synthetic SSN");

        assertNull(converter.convertToDatabaseColumn(null), "Null conversion must return null");
        assertEquals("", converter.convertToDatabaseColumn(""), "Empty conversion must return empty string");

        assertThrows(IllegalStateException.class, () -> new AesGcmAttributeConverter("short-key"),
                "Keys shorter than 32 bytes must be rejected");
    }

    @Test
    @DisplayName("BaseApiException hierarchy and HTTP status mapping")
    void testDomainExceptions() {
        ResourceNotFoundException notFound = new ResourceNotFoundException("Application", "applicationNumber", "APP-2026-98124");
        assertEquals(404, notFound.getStatus().value(), "NotFound status must be 404");
        assertTrue(notFound.getMessage().contains("APP-2026-98124"), "Message must contain identifier");

        BusinessRuleViolationException ruleViolation = new BusinessRuleViolationException("Caseworker cannot approve own high-dollar case");
        assertEquals(422, ruleViolation.getStatus().value(), "Rule violation status must be 422");
    }

    @Test
    @DisplayName("BaseDomainEvent envelope and Kafka topic constants")
    void testKafkaEventEnvelope() {
        BaseDomainEvent<String> event = BaseDomainEvent.<String>builder()
                .eventType("APPLICATION_SUBMITTED")
                .aggregateType("APPLICATION")
                .aggregateId("APP-2026-98124")
                .sourceService("application-intake-service")
                .correlationId("trace-uuid-1234")
                .payload("{\"applicant\":\"John Doe\"}")
                .build();

        assertNotNull(event.getEventId(), "Event ID must be automatically generated");
        assertNotNull(event.getTimestamp(), "Timestamp must be automatically generated");
        assertEquals("1.0", event.getSchemaVersion(), "Schema version must default to 1.0");
        assertEquals("ish.app.application.submitted.v1", EventTopics.APP_SUBMITTED, "Topic constant must match");
        assertEquals("ish.app.application.submitted.v1.DLQ", EventTopics.APP_SUBMITTED_DLQ, "DLQ topic must match");
    }

    @Test
    @DisplayName("GlobalExceptionHandler RFC 7807 exception mapping")
    void testGlobalExceptionHandler() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest mockRequest = createMockHttpRequest("/api/v1/cases/CAS-2026-9912", "test-trace-9912");

        ResourceNotFoundException ex = new ResourceNotFoundException("MasterCase", "caseNumber", "CAS-2026-9912");
        ResponseEntity<ProblemDetailResponse> response = handler.handleBaseApiException(ex, mockRequest);

        assertEquals(404, response.getStatusCode().value(), "Handler must return 404 for ResourceNotFoundException");
        assertNotNull(response.getBody(), "Response body must not be null");
        assertEquals("test-trace-9912", response.getBody().getCorrelationId(), "Correlation ID must be extracted from header");
        assertEquals("/api/v1/cases/CAS-2026-9912", response.getBody().getInstance(), "Instance URI must match request");
        assertTrue(response.getBody().getDetail().contains("CAS-2026-9912"), "Detail must contain entity ID");
    }

    @Test
    @DisplayName("HealthCheckController telemetry and correlation ID reflection")
    void testHealthCheckController() {
        HealthCheckController controller = new HealthCheckController();
        HttpServletRequest mockRequest = createMockHttpRequest("/api/v1/auth/health", "health-check-corr-id");

        ResponseEntity<Map<String, Object>> response = controller.checkHealth(mockRequest);
        assertEquals(200, response.getStatusCode().value(), "Health check must return 200 OK");
        assertNotNull(response.getBody(), "Health check response body must not be null");
        assertEquals("UP", response.getBody().get("status"), "Health status must be UP");
        assertEquals("health-check-corr-id", response.getBody().get("correlationId"), "Correlation ID must be reflected");
    }

    private static HttpServletRequest createMockHttpRequest(String uri, String correlationId) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getHeader".equals(method.getName()) && args != null && "X-Correlation-Id".equals(args[0])) {
                        return correlationId;
                    }
                    if ("getRequestURI".equals(method.getName())) {
                        return uri;
                    }
                    return null;
                }
        );
    }
}
