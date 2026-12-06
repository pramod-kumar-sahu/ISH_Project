package com.ish.cases.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.cases.dto.request.*;
import com.ish.cases.entity.ProgramType;
import com.ish.common.security.jwt.JwtTokenProvider;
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
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GovernanceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    private String tokenFor(String username, String role) {
        return jwtTokenProvider.generateAccessToken(
                username + "-uuid", username, username + "@ish.gov",
                List.of(role), List.of("GOVERNANCE_ALL"));
    }

    @Test
    void appealsShouldEnforceHearingOfficerImpartialityAndQaComplianceShouldWork() throws Exception {
        String cwJwt = tokenFor("cw.gov", "ROLE_CASEWORKER");
        String partialSupJwt = tokenFor("cw.gov", "ROLE_SUPERVISOR");
        String officerJwt = tokenFor("appeals.officer", "ROLE_APPEALS_OFFICER");
        String qaJwt = tokenFor("qa.auditor", "ROLE_QA_AUDITOR");
        String citJwt = tokenFor("cit.gov", "ROLE_CITIZEN");

        // Caseworker opens case
        MvcResult opened = mockMvc.perform(post("/api/v1/cases")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(OpenCaseRequest.builder()
                                .applicationNumber("APP-2026-90001")
                                .citizenUsername("cit.gov")
                                .primaryApplicantName("Gov Citizen")
                                .programType(ProgramType.SNAP)
                                .monthlyBenefitAmount(new BigDecimal("350.00"))
                                .certificationMonths(6)
                                .build())))
                .andExpect(status().isCreated())
                .andReturn();
        String caseNo = objectMapper.readTree(opened.getResponse().getContentAsString()).get("caseNumber").asText();

        // QA Auditor places compliance hold -> case SUSPENDED, then releases -> ACTIVE
        MvcResult holdRes = mockMvc.perform(post("/api/v1/qa/compliance-holds")
                        .header("Authorization", "Bearer " + qaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(PlaceComplianceHoldRequest.builder()
                                .caseNumber(caseNo)
                                .holdType("SUPERVISOR_AUDIT_HOLD")
                                .reason("Pending wage verification sample review")
                                .build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activeHold").value(true))
                .andReturn();
        String holdUuid = objectMapper.readTree(holdRes.getResponse().getContentAsString()).get("holdUuid").asText();

        // Citizen files Fair Hearing appeal against disputed hold/benefit
        MvcResult appRes = mockMvc.perform(post("/api/v1/appeals")
                        .header("Authorization", "Bearer " + citJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(FileAppealRequest.builder()
                                .caseNumber(caseNo)
                                .disputedDecision("Benefit amount reduced")
                                .appealReason("Submitted updated rent deduction receipt.")
                                .build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appealStatus").value("FILED"))
                .andReturn();
        String appealUuid = objectMapper.readTree(appRes.getResponse().getContentAsString()).get("appealUuid").asText();

        // Certifying worker attempting to rule on own case's appeal -> 422
        mockMvc.perform(post("/api/v1/appeals/" + appealUuid + "/decide")
                        .header("Authorization", "Bearer " + partialSupJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(DecideAppealRequest.builder()
                                .overturnedInFavorOfCitizen(false)
                                .rulingNotes("Self-review attempt")
                                .build())))
                .andExpect(status().isUnprocessableEntity());

        // Independent Hearing Officer overturns in favor of citizen -> case restored to ACTIVE
        mockMvc.perform(post("/api/v1/appeals/" + appealUuid + "/decide")
                        .header("Authorization", "Bearer " + officerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(DecideAppealRequest.builder()
                                .overturnedInFavorOfCitizen(true)
                                .rulingNotes("Rent deduction documented; shelter adjustment upheld.")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appealStatus").value("OVERTURNED_IN_FAVOR_OF_CITIZEN"));

        mockMvc.perform(patch("/api/v1/qa/compliance-holds/" + holdUuid + "/release")
                        .header("Authorization", "Bearer " + qaJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeHold").value(false));

        // QA Audit score < 90 flags remediationRequired
        mockMvc.perform(post("/api/v1/qa/audits")
                        .header("Authorization", "Bearer " + qaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RecordQaAuditRequest.builder()
                                .caseNumber(caseNo)
                                .accuracyScore(82)
                                .defectCategory("SHELTER_DEDUCTION")
                                .findings("Missing utility allowance checklist")
                                .build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.remediationRequired").value(true))
                .andExpect(jsonPath("$.auditStatus").value("REMEDIATION_REQUIRED"));

        // Citizen Support ticket creation & resolution
        MvcResult tRes = mockMvc.perform(post("/api/v1/support/tickets")
                        .header("Authorization", "Bearer " + citJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateSupportTicketRequest.builder()
                                .caseNumber(caseNo)
                                .category("EBT_CARD_ISSUE")
                                .subject("PIN reset help")
                                .description("Need PIN reset instructions.")
                                .build())))
                .andExpect(status().isCreated())
                .andReturn();
        String ticketUuid = objectMapper.readTree(tRes.getResponse().getContentAsString()).get("ticketUuid").asText();

        mockMvc.perform(patch("/api/v1/support/tickets/" + ticketUuid + "/resolve")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("resolutionNotes", "Sent portal PIN reset guide."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketStatus").value("RESOLVED"));
    }
}
