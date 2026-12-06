package com.ish.verification.provider.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.verification.entity.VerificationOutcome;
import com.ish.verification.entity.VerificationRequestStatus;
import com.ish.verification.exception.ExternalProviderUnavailableException;
import com.ish.verification.provider.AssetVerificationProvider;
import com.ish.verification.provider.ProviderResponse;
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
 * Synthetic DMV & Bank Asset Registry adapter protected by Resilience4j Retry & CircuitBreaker.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SyntheticAssetRegistryAdapter implements AssetVerificationProvider {

    private final ObjectMapper objectMapper;

    @Value("${ish.verification.discrepancy-threshold-percent:10.0}")
    private BigDecimal thresholdPercent;

    @Override
    @Retry(name = "assetProvider")
    @CircuitBreaker(name = "assetProvider", fallbackMethod = "assetFallback")
    public ProviderResponse verifyAssets(String maskedSsn, BigDecimal declaredCountableAssets, boolean simulateFault) {
        if (simulateFault) {
            throw new ExternalProviderUnavailableException("Synthetic Asset Registry unavailable");
        }

        boolean simulateUndisclosedAsset = maskedSsn.endsWith("88");
        BigDecimal registryAssets = simulateUndisclosedAsset
                ? declaredCountableAssets.add(new BigDecimal("2500.00"))
                : declaredCountableAssets;

        BigDecimal discrepancyScore = computePercentageDiscrepancy(declaredCountableAssets, registryAssets);
        VerificationOutcome outcome = discrepancyScore.compareTo(thresholdPercent) > 0
                ? VerificationOutcome.DISCREPANCY_FLAGGED
                : VerificationOutcome.VERIFIED;

        String json = toJson(Map.of(
                "provider", "SYNTHETIC_ASSET_REGISTRY",
                "ssnMasked", maskedSsn,
                "declaredCountableAssets", declaredCountableAssets,
                "verifiedRegistryAssets", registryAssets,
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
    private ProviderResponse assetFallback(String maskedSsn, BigDecimal declaredCountableAssets,
                                         boolean simulateFault, Throwable ex) {
        log.warn("Resilience4j Asset fallback triggered for {}: {}", maskedSsn, ex.getMessage());
        String json = toJson(Map.of(
                "provider", "SYNTHETIC_ASSET_REGISTRY",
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
            return "{\"provider\":\"SYNTHETIC_ASSET_REGISTRY\"}";
        }
    }
}
