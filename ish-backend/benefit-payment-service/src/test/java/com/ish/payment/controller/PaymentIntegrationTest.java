package com.ish.payment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.events.EventTopics;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.payment.dto.request.IssueLedgerTransactionRequest;
import com.ish.payment.dto.request.ProvisionBenefitAccountRequest;
import com.ish.payment.dto.request.RunPayoutBatchRequest;
import com.ish.payment.entity.LedgerEntryType;
import com.ish.payment.entity.PaymentChannel;
import com.ish.payment.entity.ProgramType;
import com.ish.payment.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentIntegrationTest {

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
                List.of(role), List.of("PAYMENT_READ", "PAYMENT_ISSUE"));
    }

    @Test
    void healthShouldBePublic() throws Exception {
        mockMvc.perform(get("/api/v1/payments/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("benefit-payment-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldEnforceIdempotentIssuanceDoubleEntryBalanceAndCitizenIsolation() throws Exception {
        String financeJwt = tokenFor("fin.officer", "ROLE_FINANCE_OFFICER");
        String ownerCitJwt = tokenFor("cit.ebt", "ROLE_CITIZEN");
        String otherCitJwt = tokenFor("cit.intruder", "ROLE_CITIZEN");

        // 1. Provision account
        mockMvc.perform(post("/api/v1/payments/accounts")
                        .header("Authorization", "Bearer " + financeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ProvisionBenefitAccountRequest.builder()
                                .caseNumber("CASE-2026-60001")
                                .citizenUsername("cit.ebt")
                                .programType(ProgramType.SNAP)
                                .paymentChannel(PaymentChannel.EBT_CARD)
                                .monthlyAuthorized(new BigDecimal("536.00"))
                                .build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentBalance").value(0));

        // 2. Credit issuance with idempotency key
        IssueLedgerTransactionRequest issueReq = IssueLedgerTransactionRequest.builder()
                .caseNumber("CASE-2026-60001")
                .idempotencyKey("IDEM-SNAP-2026-12-60001")
                .entryType(LedgerEntryType.CREDIT_ISSUED)
                .amount(new BigDecimal("536.00"))
                .billingPeriod("2026-12")
                .referenceCode("DEC-2026-INIT")
                .build();

        mockMvc.perform(post("/api/v1/payments/issue")
                        .header("Authorization", "Bearer " + financeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(issueReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balanceAfter").value(536.00))
                .andExpect(jsonPath("$.idempotentReplay").value(false));

        // 3. Replaying same idempotencyKey MUST NOT double-credit balance
        mockMvc.perform(post("/api/v1/payments/issue")
                        .header("Authorization", "Bearer " + financeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(issueReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balanceAfter").value(536.00))
                .andExpect(jsonPath("$.idempotentReplay").value(true));

        // 4. Attempting debit greater than current balance -> 422 Unprocessable Entity
        mockMvc.perform(post("/api/v1/payments/issue")
                        .header("Authorization", "Bearer " + financeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(IssueLedgerTransactionRequest.builder()
                                .caseNumber("CASE-2026-60001")
                                .idempotencyKey("IDEM-OVERDRAFT-ATTEMPT")
                                .entryType(LedgerEntryType.DEBIT_DISBURSED)
                                .amount(new BigDecimal("999.00"))
                                .billingPeriod("2026-12")
                                .build())))
                .andExpect(status().isUnprocessableEntity());

        // 5. Outbox check
        assertThat(outboxEventRepository.findAll())
                .anySatisfy(e -> {
                    assertThat(e.getTopic()).isEqualTo(EventTopics.BENEFIT_DISBURSED);
                    assertThat(e.getAggregateId()).isEqualTo("CASE-2026-60001");
                });

        // 6. Owner citizen can read /my-ledger; intruder gets 403 on case ledger
        mockMvc.perform(get("/api/v1/payments/my-ledger")
                        .header("Authorization", "Bearer " + ownerCitJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAvailableBalance").value(536.00));

        mockMvc.perform(get("/api/v1/payments/case/CASE-2026-60001")
                        .header("Authorization", "Bearer " + otherCitJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/payments/case/CASE-2026-60001/paged?page=0&size=10")
                        .header("Authorization", "Bearer " + ownerCitJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].caseNumber").value("CASE-2026-60001"));

        mockMvc.perform(get("/api/v1/payments/case/CASE-2026-60001/paged")
                        .header("Authorization", "Bearer " + otherCitJwt))
                .andExpect(status().isForbidden());
    }

    @Test
    void monthlyBatchShouldRunIdempotentlyAndDenyCitizenExecution() throws Exception {
        String financeJwt = tokenFor("fin.batch", "ROLE_FINANCE_OFFICER");
        String citizenJwt = tokenFor("cit.nobatch", "ROLE_CITIZEN");

        mockMvc.perform(post("/api/v1/payments/accounts")
                        .header("Authorization", "Bearer " + financeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ProvisionBenefitAccountRequest.builder()
                                .caseNumber("CASE-2026-60002")
                                .citizenUsername("cit.nobatch")
                                .programType(ProgramType.TANF)
                                .monthlyAuthorized(new BigDecimal("420.00"))
                                .build())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/payments/batches/run")
                        .header("Authorization", "Bearer " + citizenJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RunPayoutBatchRequest.builder()
                                .programType(ProgramType.TANF)
                                .billingPeriod("2026-12")
                                .build())))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/payments/batches/run")
                        .header("Authorization", "Bearer " + financeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RunPayoutBatchRequest.builder()
                                .programType(ProgramType.TANF)
                                .billingPeriod("2026-12")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCasesProcessed").value(1))
                .andExpect(jsonPath("$.totalAmountDisbursed").value(420.00));

        // Re-running batch for same period & program skips already-paid account cleanly
        mockMvc.perform(post("/api/v1/payments/batches/run")
                        .header("Authorization", "Bearer " + financeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RunPayoutBatchRequest.builder()
                                .programType(ProgramType.TANF)
                                .billingPeriod("2026-12")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCasesProcessed").value(0));
    }
}
