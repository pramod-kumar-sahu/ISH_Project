package com.ish.cases.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.cases.dto.request.*;
import com.ish.cases.entity.*;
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
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CaseManagementIntegrationTest {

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
    void healthShouldBePublic() throws Exception {
        mockMvc.perform(get("/api/v1/cases/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("case-management-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void standardCaseBelowThresholdShouldActivateImmediatelyWithRecertTaskAndOutbox() throws Exception {
        String cwJwt = tokenFor("cw.standard", "ROLE_CASEWORKER");
        String citJwt = tokenFor("cit.owner", "ROLE_CITIZEN");
        String otherCitJwt = tokenFor("cit.other", "ROLE_CITIZEN");

        OpenCaseRequest req = OpenCaseRequest.builder()
                .applicationNumber("APP-2026-50001")
                .citizenUsername("cit.owner")
                .primaryApplicantName("Owner Citizen")
                .programType(ProgramType.SNAP)
                .monthlyBenefitAmount(new BigDecimal("450.00"))
                .certificationMonths(6)
                .build();

        MvcResult created = mockMvc.perform(post("/api/v1/cases")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.supervisorApprovalRequired").value(false))
                .andReturn();

        String caseNumber = objectMapper.readTree(created.getResponse().getContentAsString()).get("caseNumber").asText();

        assertThat(outboxEventRepository.findAll())
                .anySatisfy(e -> {
                    assertThat(e.getTopic()).isEqualTo(EventTopics.CASE_CERTIFIED);
                    assertThat(e.getAggregateId()).isEqualTo(caseNumber);
                });

        // Owner citizen can read own case; unrelated citizen gets 403
        mockMvc.perform(get("/api/v1/cases/" + caseNumber)
                        .header("Authorization", "Bearer " + citJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseNumber").value(caseNumber));

        mockMvc.perform(get("/api/v1/cases/" + caseNumber)
                        .header("Authorization", "Bearer " + otherCitJwt))
                .andExpect(status().isForbidden());

        // Tasks, notes, and appointment workflow
        mockMvc.perform(post("/api/v1/cases/" + caseNumber + "/notes")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateCaseNoteRequest.builder()
                                .noteType("VERIFICATION")
                                .content("Verified paystubs matched reported income.")
                                .build())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateAppointmentRequest.builder()
                                .caseNumber(caseNumber)
                                .appointmentType(AppointmentType.INTAKE_INTERVIEW)
                                .channel(AppointmentChannel.VIDEO)
                                .scheduledAt(Instant.now().plus(3, ChronoUnit.DAYS))
                                .meetingNotes("Initial SNAP orientation call")
                                .build())))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tasks/case/" + caseNumber)
                        .header("Authorization", "Bearer " + cwJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].taskType").value("RECERTIFICATION"));
    }

    @Test
    void highBenefitCaseShouldEnforceFourEyesSeparationOfDutiesForSupervisorApproval() throws Exception {
        String dualRoleMakerJwt = tokenFor("dual.maker", "ROLE_SUPERVISOR");
        String independentSupJwt = tokenFor("independent.sup", "ROLE_SUPERVISOR");

        OpenCaseRequest highBenefitReq = OpenCaseRequest.builder()
                .applicationNumber("APP-2026-50099")
                .citizenUsername("cit.high")
                .primaryApplicantName("Large Household")
                .programType(ProgramType.SNAP)
                .monthlyBenefitAmount(new BigDecimal("1450.00"))
                .certificationMonths(6)
                .build();

        MvcResult created = mockMvc.perform(post("/api/v1/cases")
                        .header("Authorization", "Bearer " + dualRoleMakerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(highBenefitReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseStatus").value("PENDING_SUPERVISOR_APPROVAL"))
                .andExpect(jsonPath("$.supervisorApprovalRequired").value(true))
                .andReturn();

        String caseNumber = objectMapper.readTree(created.getResponse().getContentAsString()).get("caseNumber").asText();

        // Same user trying to self-approve -> 422 BusinessRuleViolationException
        SupervisorApprovalRequest approveReq = SupervisorApprovalRequest.builder()
                .approved(true)
                .notes("Verified 6-person household hardship calculations.")
                .build();

        mockMvc.perform(post("/api/v1/cases/" + caseNumber + "/supervisor-approve")
                        .header("Authorization", "Bearer " + dualRoleMakerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isUnprocessableEntity());

        // Different supervisor approves cleanly -> ACTIVE + outbox event
        mockMvc.perform(post("/api/v1/cases/" + caseNumber + "/supervisor-approve")
                        .header("Authorization", "Bearer " + independentSupJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.approvedBySupervisor").value("independent.sup"));
    }
}
