package com.ish.cases.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.cases.dto.request.*;
import com.ish.cases.entity.ChangeReportStatus;
import com.ish.cases.entity.ChangeType;
import com.ish.cases.entity.ProgramType;
import com.ish.cases.repository.OutboxEventRepository;
import com.ish.common.events.EventTopics;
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
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LifecycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    private String tokenFor(String username, String role) {
        return jwtTokenProvider.generateAccessToken(
                username + "-uuid", username, username + "@ish.gov",
                List.of(role), List.of("CASE_READ", "CASE_WRITE"));
    }

    @Test
    void changeReportingAndRecertificationShouldUpdateCaseAndEmitEvents() throws Exception {
        String cwJwt = tokenFor("cw.life", "ROLE_CASEWORKER");
        String citJwt = tokenFor("cit.life", "ROLE_CITIZEN");

        // Open case
        MvcResult opened = mockMvc.perform(post("/api/v1/cases")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(OpenCaseRequest.builder()
                                .applicationNumber("APP-2026-80001")
                                .citizenUsername("cit.life")
                                .primaryApplicantName("Life Cycle")
                                .programType(ProgramType.SNAP)
                                .monthlyBenefitAmount(new BigDecimal("400.00"))
                                .certificationMonths(6)
                                .build())))
                .andExpect(status().isCreated())
                .andReturn();
        String caseNumber = objectMapper.readTree(opened.getResponse().getContentAsString()).get("caseNumber").asText();

        // Citizen reports income reduction change
        MvcResult chgRes = mockMvc.perform(post("/api/v1/cases/" + caseNumber + "/changes")
                        .header("Authorization", "Bearer " + citJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ReportChangeRequest.builder()
                                .changeType(ChangeType.INCOME_CHANGE)
                                .reportedEffectiveDate(LocalDate.now())
                                .newMonthlyIncome(new BigDecimal("600.00"))
                                .description("Hours cut at warehouse")
                                .build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportStatus").value("SUBMITTED"))
                .andReturn();
        String changeUuid = objectMapper.readTree(chgRes.getResponse().getContentAsString()).get("changeUuid").asText();

        assertThat(outboxEventRepository.findAll())
                .anySatisfy(e -> assertThat(e.getTopic()).isEqualTo(EventTopics.CHANGE_REPORTED));

        // Staff reviews and applies adjusted monthly benefit
        mockMvc.perform(patch("/api/v1/cases/changes/" + changeUuid + "/review")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ReviewChangeReportRequest.builder()
                                .status(ChangeReportStatus.APPLIED)
                                .adjustedMonthlyBenefit(new BigDecimal("525.00"))
                                .reviewNotes("Verified reduced hours; benefit increased to $525/mo.")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportStatus").value("APPLIED"));

        // Citizen submits recertification -> Staff approves and extends certification window
        MvcResult recRes = mockMvc.perform(post("/api/v1/cases/" + caseNumber + "/recertifications")
                        .header("Authorization", "Bearer " + citJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(SubmitRecertificationRequest.builder()
                                .selfAttestedIncome(new BigDecimal("600.00"))
                                .householdSize(3)
                                .build())))
                .andExpect(status().isCreated())
                .andReturn();
        String recertUuid = objectMapper.readTree(recRes.getResponse().getContentAsString()).get("recertUuid").asText();

        mockMvc.perform(post("/api/v1/cases/recertifications/" + recertUuid + "/process")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ApproveRecertificationRequest.builder()
                                .approved(true)
                                .renewedMonthlyBenefit(new BigDecimal("540.00"))
                                .renewalMonths(6)
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.newCertificationEndDate").isNotEmpty());
    }
}
