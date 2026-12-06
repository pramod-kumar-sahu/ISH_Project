package com.ish.verification.provider;

import java.math.BigDecimal;

public interface AssetVerificationProvider {
    ProviderResponse verifyAssets(String maskedSsn, BigDecimal declaredCountableAssets, boolean simulateFault);
}
