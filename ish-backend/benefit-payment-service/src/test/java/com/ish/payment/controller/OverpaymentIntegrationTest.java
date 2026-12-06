package com.ish.payment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.payment.dto.request.CreateOverpaymentClaimRequest;
import com.ish.payment.dto.request.IssueLedgerTransactionRequest;
import com.ish.payment.dto.request.ProvisionBenefitAccountRequest;
import com.ish.payment.dto.request.RecoupOverpaymentRequest;
import com.ish.payment.entity.LedgerEntryType;
import com.ish.payment.entity.ProgramType;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OverpaymentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    private String tokenFor(String username, String role) {
        return jwtTokenProvider.generateAccessToken(
                username + "-uuid", username, username + "@ish.gov",
                List.of(role), List.of("PAYMENT_READ", "PAYMENT_ISSUE"));
    }

    @Test
    void shouldCreateOverpaymentClaimEnforceMonthlyCapAndRecoupFromEbtBalance() throws Exception {
        String finJwt = tokenFor("fin.overpay", "ROLE_FINANCE_OFFICER");
        String citJwt = tokenFor("cit.overpay", "ROLE_CITIZEN");

        // Provision & fund account ($500 balance)
        mockMvc.perform(post("/api/v1/payments/accounts")
                        .header("Authorization", "Bearer " + finJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ProvisionBenefitAccountRequest.builder()
                                .caseNumber("CASE-2026-80002")
                                .citizenUsername("cit.overpay")
                                .programType(ProgramType.SNAP)
                                .monthlyAuthorized(new BigDecimal("500.00"))
                                .build())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/payments/issue")
                        .header("Authorization", "Bearer " + finJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(IssueLedgerTransactionRequest.builder()
                                .caseNumber("CASE-2026-80002")
                                .idempotencyKey("FUND-80002")
                                .entryType(LedgerEntryType.CREDIT_ISSUED)
                                .amount(new BigDecimal("500.00"))
                                .billingPeriod("2026-12")
                                .build())))
                .andExpect(status().isOk());

        // Create overpayment claim ($200 overpaid, $50/mo cap)
        MvcResult claimRes = mockMvc.perform(post("/api/v1/payments/overpayments")
                        .header("Authorization", "Bearer " + finJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateOverpaymentClaimRequest.builder()
                                .caseNumber("CASE-2026-80002")
                                .overpaymentReason("UNREPORTED_INCOME")
                                .overpaidAmount(new BigDecimal("200.00"))
                                .monthlyRecoupmentCap(new BigDecimal("50.00"))
                                .build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.remainingBalance").value(200.00))
                .andReturn();
        String claimUuid = objectMapper.readTree(claimRes.getResponse().getContentAsString()).get("claimUuid").asText();

        // Attempt recoupment above $50 statutory cap -> 422
        mockMvc.perform(post("/api/v1/payments/overpayments/" + claimUuid + "/recoup")
                        .header("Authorization", "Bearer " + finJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RecoupOverpaymentRequest.builder()
                                .idempotencyKey("REC-CAP-FAIL")
                                .recoupAmount(new BigDecimal("100.00"))
                                .billingPeriod("2026-12")
                                .build())))
                .andExpect(status().isUnprocessableEntity());

        // Execute valid $50 recoupment -> claim RECOVERING ($150 remaining), citizen balance $450
        mockMvc.perform(post("/api/v1/payments/overpayments/" + claimUuid + "/recoup")
                        .header("Authorization", "Bearer " + finJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RecoupOverpaymentRequest.builder()
                                .idempotencyKey("REC-VALID-DEC")
                                .recoupAmount(new BigDecimal("50.00"))
                                .billingPeriod("2026-12")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimStatus").value("RECOVERING"))
                .andExpect(jsonPath("$.remainingBalance").value(150.00));

        mockMvc.perform(get("/api/v1/payments/my-ledger")
                        .header("Authorization", "Bearer " + citJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAvailableBalance").value(450.00));
    }
}
