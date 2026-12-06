package com.ish.verification.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.verification.dto.request.TriggerVerificationRequest;
import com.ish.verification.dto.request.VerificationOverrideRequest;
import com.ish.verification.repository.OutboxEventRepository;
import com.ish.verification.repository.VerificationRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VerificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private VerificationRequestRepository requestRepository;
    @Autowired
    private OutboxEventRepository outboxEventRepository;

    private String caseworkerToken;
    private String citizenToken;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        requestRepository.deleteAll();

        caseworkerToken = jwtTokenProvider.generateAccessToken(
                "cw-uuid-1", "worker.jane", "jane@ish.test",
                List.of("ROLE_CASEWORKER"), List.of("APP_READ", "TASK_WORK"));

        citizenToken = jwtTokenProvider.generateAccessToken(
                "cit-uuid-1", "citizen.alice", "alice@ish.test",
                List.of("ROLE_CITIZEN"), List.of("APP_READ", "APP_SUBMIT"));
    }

    @Test
    @DisplayName("Triggers SSA, Wage, and Asset checks cleanly and persists VerificationCompleted outbox event")
    void triggerCleanVerificationsSuccess() throws Exception {
        TriggerVerificationRequest req = TriggerVerificationRequest.builder()
                .applicationNumber("APP-2026-30001")
                .memberUuid("mem-uuid-1")
                .applicantName("Alice Applicant")
                .ssn("999-12-4455")
                .declaredMonthlyIncome(new BigDecimal("1200.00"))
                .declaredCountableAssets(new BigDecimal("400.00"))
                .employerName("Springfield Grocery")
                .simulateExternalFault(false)
                .build();

        mockMvc.perform(post("/api/v1/verifications/trigger")
                        .header("Authorization", "Bearer " + caseworkerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationNumber").value("APP-2026-30001"))
                .andExpect(jsonPath("$.overallStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.manualReviewRequired").value(false))
                .andExpect(jsonPath("$.checks", hasSize(3)));

        assertEquals(1, outboxEventRepository.count());

        mockMvc.perform(get("/api/v1/verifications/application/APP-2026-30001")
                        .header("Authorization", "Bearer " + caseworkerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checks", hasSize(3)));
    }

    @Test
    @DisplayName("Flags discrepancy and allows caseworker override with justification")
    void discrepancyFlaggedAndOverriddenByCaseworker() throws Exception {
        TriggerVerificationRequest req = TriggerVerificationRequest.builder()
                .applicationNumber("APP-2026-30002")
                .memberUuid("mem-uuid-2")
                .applicantName("Bob Discrepancy")
                .ssn("999-12-9999")
                .declaredMonthlyIncome(new BigDecimal("1000.00"))
                .declaredCountableAssets(new BigDecimal("200.00"))
                .employerName("Metro Logistics")
                .simulateExternalFault(false)
                .build();

        MvcResult res = mockMvc.perform(post("/api/v1/verifications/trigger")
                        .header("Authorization", "Bearer " + caseworkerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").value("DISCREPANCY_FLAGGED"))
                .andExpect(jsonPath("$.manualReviewRequired").value(true))
                .andReturn();

        JsonNode report = objectMapper.readTree(res.getResponse().getContentAsString());
        String wageReqUuid = null;
        for (JsonNode check : report.get("checks")) {
            if ("WAGE_CLEARINGHOUSE".equals(check.get("verificationType").asText())) {
                wageReqUuid = check.get("requestUuid").asText();
            }
        }

        // Citizen cannot override -> 403
        mockMvc.perform(post("/api/v1/verifications/" + wageReqUuid + "/override")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new VerificationOverrideRequest("Verified paper paystubs uploaded by citizen."))))
                .andExpect(status().isForbidden());

        // Caseworker overrides -> 200 OK
        mockMvc.perform(post("/api/v1/verifications/" + wageReqUuid + "/override")
                        .header("Authorization", "Bearer " + caseworkerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new VerificationOverrideRequest("Verified quarterly bonus ended last month via paystubs."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("OVERRIDDEN"))
                .andExpect(jsonPath("$.overriddenBy").value("worker.jane"));
    }

    @Test
    @DisplayName("Resilience4j fallback degrades gracefully to PENDING_MANUAL_REVIEW on simulated provider fault")
    void resilience4jFallbackDegradesGracefullyOnFault() throws Exception {
        TriggerVerificationRequest faultReq = TriggerVerificationRequest.builder()
                .applicationNumber("APP-2026-30003")
                .memberUuid("mem-uuid-3")
                .applicantName("Grace Fallback")
                .ssn("999-12-4455")
                .declaredMonthlyIncome(new BigDecimal("500.00"))
                .declaredCountableAssets(new BigDecimal("100.00"))
                .employerName("FAULT_HUB")
                .simulateExternalFault(true)
                .build();

        mockMvc.perform(post("/api/v1/verifications/trigger")
                        .header("Authorization", "Bearer " + caseworkerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(faultReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").value("PENDING_MANUAL_REVIEW"))
                .andExpect(jsonPath("$.manualReviewRequired").value(true))
                .andExpect(jsonPath("$.checks[0].outcome").value("PENDING_MANUAL_REVIEW"));
    }

    @Test
    @DisplayName("Validates input, health check, and RBAC restrictions")
    void healthValidationAndRbacChecks() throws Exception {
        mockMvc.perform(get("/api/v1/verifications/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/v1/verifications/application/APP-2026-30001")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/verifications/trigger")
                        .header("Authorization", "Bearer " + caseworkerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }
}
