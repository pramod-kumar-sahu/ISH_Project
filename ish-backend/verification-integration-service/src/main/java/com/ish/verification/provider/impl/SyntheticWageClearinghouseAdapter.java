package com.ish.verification.provider.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.verification.entity.VerificationOutcome;
import com.ish.verification.entity.VerificationRequestStatus;
import com.ish.verification.exception.ExternalProviderUnavailableException;
import com.ish.verification.provider.ProviderResponse;
import com.ish.verification.provider.WageVerificationProvider;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Map;

/**
 * Synthetic State Wage Clearinghouse adapter protected by Resilience4j Retry & CircuitBreaker.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SyntheticWageClearinghouseAdapter implements WageVerificationProvider {

    private final ObjectMapper objectMapper;

    @Value("${ish.verification.discrepancy-threshold-percent:10.0}")
    private BigDecimal thresholdPercent;

    @Override
    @Retry(name = "wageProvider")
    @CircuitBreaker(name = "wageProvider", fallbackMethod = "wageFallback")
    public ProviderResponse verifyWages(String maskedSsn, BigDecimal declaredMonthlyIncome,
                                        String employerName, boolean simulateFault) {
        if (simulateFault || "FAULT_HUB".equalsIgnoreCase(employerName)) {
            throw new ExternalProviderUnavailableException("Synthetic Wage Clearinghouse unreachable");
        }

        boolean simulateMismatch = maskedSsn.endsWith("99")
                || (employerName != null && employerName.toUpperCase().contains("MISMATCH"));

        BigDecimal verifiedMonthlyWage = declaredMonthlyIncome;
        if (simulateMismatch) {
            verifiedMonthlyWage = declaredMonthlyIncome.compareTo(BigDecimal.ZERO) == 0
                    ? new BigDecimal("1500.00")
                    : declaredMonthlyIncome.multiply(new BigDecimal("1.40")).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal discrepancyScore = computePercentageDiscrepancy(declaredMonthlyIncome, verifiedMonthlyWage);
        VerificationOutcome outcome = discrepancyScore.compareTo(thresholdPercent) > 0
                ? VerificationOutcome.DISCREPANCY_FLAGGED
                : VerificationOutcome.VERIFIED;

        String json = toJson(Map.of(
                "provider", "SYNTHETIC_STATE_WAGE_HUB",
                "ssnMasked", maskedSsn,
                "employer", employerName != null ? employerName : "NONE_REPORTED",
                "declaredMonthlyIncome", declaredMonthlyIncome,
                "verifiedMonthlyWage", verifiedMonthlyWage,
                "discrepancyPercent", discrepancyScore,
                "checkedAt", Instant.now().toString()
        ));

        return ProviderResponse.builder()
                .requestStatus(VerificationRequestStatus.COMPLETED)
                .outcome(outcome)
                .discrepancyScore(discrepancyScore)
                .rawResponseJson(json)
                .build();
    }

    @SuppressWarnings("unused")
    private ProviderResponse wageFallback(String maskedSsn, BigDecimal declaredMonthlyIncome,
                                        String employerName, boolean simulateFault, Throwable ex) {
        log.warn("Resilience4j Wage fallback triggered for {}: {}", maskedSsn, ex.getMessage());
        String json = toJson(Map.of(
                "provider", "SYNTHETIC_STATE_WAGE_HUB",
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

    private BigDecimal computePercentageDiscrepancy(BigDecimal declared, BigDecimal external) {
        BigDecimal diff = declared.subtract(external).abs();
        if (diff.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal denominator = external.max(BigDecimal.ONE);
        BigDecimal pct = diff.multiply(new BigDecimal("100"))
                .divide(denominator, 2, RoundingMode.HALF_UP);
        return pct.min(new BigDecimal("100.00"));
    }

    private String toJson(Map<String, Object> body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (Exception ex) {
            return "{\"provider\":\"SYNTHETIC_STATE_WAGE_HUB\"}";
        }
    }
}
