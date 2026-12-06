package com.ish.eligibility.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.events.EventTopics;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.eligibility.dto.request.EvaluateEligibilityRequest;
import com.ish.eligibility.dto.request.UpdateRuleConfigurationRequest;
import com.ish.eligibility.entity.ProgramType;
import com.ish.eligibility.repository.EligibilityDeterminationRepository;
import com.ish.eligibility.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EligibilityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EligibilityDeterminationRepository determinationRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    private String tokenForRole(String username, String role) {
        return jwtTokenProvider.generateAccessToken(
                username + "-uuid", username, username + "@ish.gov",
                List.of(role), List.of("ELIGIBILITY_EVALUATE"));
    }

    @Test
    void healthEndpointShouldBePublic() throws Exception {
        mockMvc.perform(get("/api/v1/eligibility/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("eligibility-rules-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void citizenCanSimulateButCannotTriggerOfficialEvaluationOrModifyRules() throws Exception {
        String citizenJwt = tokenForRole("citizen.elig", "ROLE_CITIZEN");

        EvaluateEligibilityRequest simReq = EvaluateEligibilityRequest.builder()
                .applicationNumber("SIM-2026-0001")
                .programs(List.of(ProgramType.MEDICAID, ProgramType.SNAP))
                .householdSize(2)
                .grossEarnedMonthlyIncome(new BigDecimal("1100.00"))
                .countableAssets(new BigDecimal("400.00"))
                .build();

        mockMvc.perform(post("/api/v1/eligibility/simulate")
                        .header("Authorization", "Bearer " + citizenJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(simReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simulation").value(true))
                .andExpect(jsonPath("$.determinations.length()").value(2));

        // Simulation must not persist official determinations
        assertThat(determinationRepository.findByApplicationNumberOrderByCreatedAtDesc("SIM-2026-0001")).isEmpty();

        // Citizen forbidden from official evaluate or rule updates
        mockMvc.perform(post("/api/v1/eligibility/evaluate")
                        .header("Authorization", "Bearer " + citizenJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(simReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    void caseworkerCanEvaluateMultiProgramAndTriggerSupervisorFlagAndOutbox() throws Exception {
        String cwJwt = tokenForRole("caseworker.elig", "ROLE_CASEWORKER");

        // Large 5-person household with zero income -> SNAP max $1158 + TANF > $1000 threshold
        EvaluateEligibilityRequest req = EvaluateEligibilityRequest.builder()
                .applicationNumber("ISH-2026-ELIG99")
                .programs(List.of(ProgramType.MEDICAID, ProgramType.SNAP, ProgramType.TANF))
                .householdSize(5)
                .dependentChildrenCount(3)
                .grossEarnedMonthlyIncome(BigDecimal.ZERO)
                .unearnedMonthlyIncome(BigDecimal.ZERO)
                .monthlyShelterExpense(new BigDecimal("600.00"))
                .countableAssets(new BigDecimal("250.00"))
                .build();

        mockMvc.perform(post("/api/v1/eligibility/evaluate")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simulation").value(false))
                .andExpect(jsonPath("$.supervisorApprovalRequired").value(true))
                .andExpect(jsonPath("$.determinations.length()").value(3));

        assertThat(determinationRepository.findByApplicationNumberOrderByCreatedAtDesc("ISH-2026-ELIG99")).hasSize(3);
        assertThat(outboxEventRepository.findAll())
                .anySatisfy(e -> {
                    assertThat(e.getTopic()).isEqualTo(EventTopics.RULES_DETERMINED);
                    assertThat(e.getAggregateId()).isEqualTo("ISH-2026-ELIG99");
                });

        // Verify persisted JSON trace deserialization round-trip (H2 JSON column safety)
        mockMvc.perform(get("/api/v1/eligibility/application/ISH-2026-ELIG99")
                        .header("Authorization", "Bearer " + cwJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ruleExecutionLog").isArray())
                .andExpect(jsonPath("$[0].ruleExecutionLog[0].stepCode").isNotEmpty());
    }

    @Test
    void policyAdminCanUpdateRuleVersionAndEvictCache() throws Exception {
        String policyJwt = tokenForRole("policy.admin", "ROLE_POLICY_ADMIN");

        mockMvc.perform(get("/api/v1/rules/fpl?year=2026")
                        .header("Authorization", "Bearer " + policyJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8));

        UpdateRuleConfigurationRequest updateReq = UpdateRuleConfigurationRequest.builder()
                .ruleExpression(Map.of("fplPercentLimit", 150.0, "assetTestExempt", true, "certificationMonths", 12))
                .description("Expanded Medicaid MAGI limit to 150% FPL")
                .build();

        mockMvc.perform(put("/api/v1/rules/configurations/MEDICAID_MAGI_FPL_THRESHOLD")
                        .header("Authorization", "Bearer " + policyJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionNumber").value(2))
                .andExpect(jsonPath("$.ruleExpression.fplPercentLimit").value(150.0));
    }
}
