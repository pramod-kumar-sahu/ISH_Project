package com.ish.verification.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.verification.entity.VerificationOutcome;
import com.ish.verification.provider.impl.SyntheticAssetRegistryAdapter;
import com.ish.verification.provider.impl.SyntheticSsaProviderAdapter;
import com.ish.verification.provider.impl.SyntheticWageClearinghouseAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyntheticAdaptersUnitTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void ssaAdapterVerifiesValidAndFlagsMismatchWithoutExposingRawSsn() {
        SyntheticSsaProviderAdapter ssa = new SyntheticSsaProviderAdapter(objectMapper);

        ProviderResponse ok = ssa.verifyIdentity("***-**-4455", "999-12-4455", "John Doe", false);
        assertEquals(VerificationOutcome.VERIFIED, ok.getOutcome());
        assertEquals(new BigDecimal("0.00"), ok.getDiscrepancyScore());
        assertFalse(ok.getRawResponseJson().contains("999-12-4455"));

        ProviderResponse mismatch = ssa.verifyIdentity("***-**-1111", "999-00-1111", "Bad Match", false);
        assertEquals(VerificationOutcome.DISCREPANCY_FLAGGED, mismatch.getOutcome());
        assertEquals(new BigDecimal("100.00"), mismatch.getDiscrepancyScore());
    }

    @Test
    void wageAdapterComputesPercentageDiscrepancy() {
        SyntheticWageClearinghouseAdapter wage = new SyntheticWageClearinghouseAdapter(objectMapper);
        ReflectionTestUtils.setField(wage, "thresholdPercent", new BigDecimal("10.0"));

        ProviderResponse ok = wage.verifyWages("***-**-4455", new BigDecimal("1000.00"), "Acme Corp", false);
        assertEquals(VerificationOutcome.VERIFIED, ok.getOutcome());

        ProviderResponse flagged = wage.verifyWages("***-**-9999", new BigDecimal("1000.00"), "Acme Corp", false);
        assertEquals(VerificationOutcome.DISCREPANCY_FLAGGED, flagged.getOutcome());
        assertTrue(flagged.getDiscrepancyScore().compareTo(new BigDecimal("10.00")) > 0);
    }

    @Test
    void assetAdapterDetectsUndisclosedAssets() {
        SyntheticAssetRegistryAdapter asset = new SyntheticAssetRegistryAdapter(objectMapper);
        ReflectionTestUtils.setField(asset, "thresholdPercent", new BigDecimal("10.0"));

        ProviderResponse ok = asset.verifyAssets("***-**-4455", new BigDecimal("500.00"), false);
        assertEquals(VerificationOutcome.VERIFIED, ok.getOutcome());

        ProviderResponse flagged = asset.verifyAssets("***-**-8888", new BigDecimal("500.00"), false);
        assertEquals(VerificationOutcome.DISCREPANCY_FLAGGED, flagged.getOutcome());
        assertTrue(flagged.getDiscrepancyScore().compareTo(new BigDecimal("50.00")) > 0);
    }
}
