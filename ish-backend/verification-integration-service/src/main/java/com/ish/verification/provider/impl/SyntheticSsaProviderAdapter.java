package com.ish.verification.provider.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.verification.entity.VerificationOutcome;
import com.ish.verification.entity.VerificationRequestStatus;
import com.ish.verification.exception.ExternalProviderUnavailableException;
import com.ish.verification.provider.IdentityVerificationProvider;
import com.ish.verification.provider.ProviderResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * Synthetic SSA Identity Clearinghouse adapter protected by Resilience4j Retry & CircuitBreaker.
 * Never connects to real government SSA endpoints.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SyntheticSsaProviderAdapter implements IdentityVerificationProvider {

    private final ObjectMapper objectMapper;

    @Override
    @Retry(name = "ssaProvider")
    @CircuitBreaker(name = "ssaProvider", fallbackMethod = "ssaFallback")
    public ProviderResponse verifyIdentity(String maskedSsn, String normalizedSsn,
                                           String applicantName, boolean simulateFault) {
        if (simulateFault || normalizedSsn.startsWith("999-99-")) {
            throw new ExternalProviderUnavailableException("Synthetic SSA clearinghouse timeout for " + maskedSsn);
        }

        boolean mismatch = normalizedSsn.startsWith("999-00-");
        VerificationOutcome outcome = mismatch
                ? VerificationOutcome.DISCREPANCY_FLAGGED
                : VerificationOutcome.VERIFIED;
        BigDecimal score = mismatch ? new BigDecimal("100.00") : BigDecimal.ZERO.setScale(2);

        String json = toJson(Map.of(
                "provider", "SYNTHETIC_SSA_HUB",
                "ssnMasked", maskedSsn,
                "applicantName", applicantName,
                "ssnStatus", mismatch ? "NAME_SSN_MISMATCH" : "VALID_SYNTHETIC_MATCH",
                "deathMasterFileFlag", false,
                "checkedAt", Instant.now().toString()
        ));

        return ProviderResponse.builder()
                .requestStatus(VerificationRequestStatus.COMPLETED)
                .outcome(outcome)
                .discrepancyScore(score)
                .rawResponseJson(json)
                .build();
    }

    @SuppressWarnings("unused")
    private ProviderResponse ssaFallback(String maskedSsn, String normalizedSsn,
                                       String applicantName, boolean simulateFault, Throwable ex) {
        log.warn("Resilience4j SSA fallback triggered for {}: {}", maskedSsn, ex.getMessage());
        String json = toJson(Map.of(
                "provider", "SYNTHETIC_SSA_HUB",
                "ssnMasked", maskedSsn,
                "fallbackReason", ex.getMessage() != null ? ex.getMessage() : "Circuit open / timeout",
                "checkedAt", Instant.now().toString()
        ));
        return ProviderResponse.builder()
                .requestStatus(VerificationRequestStatus.TIMED_OUT)
                .outcome(VerificationOutcome.PENDING_MANUAL_REVIEW)
                .discrepancyScore(new BigDecimal("100.00"))
                .rawResponseJson(json)
                .build();
    }

    private String toJson(Map<String, Object> body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (Exception ex) {
            return "{\"provider\":\"SYNTHETIC_SSA_HUB\"}";
        }
    }
}
