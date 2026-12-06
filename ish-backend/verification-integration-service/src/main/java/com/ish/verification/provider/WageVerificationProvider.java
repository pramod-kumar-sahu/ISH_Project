package com.ish.verification.provider;

import java.math.BigDecimal;

public interface WageVerificationProvider {
    ProviderResponse verifyWages(String maskedSsn, BigDecimal declaredMonthlyIncome, String employerName, boolean simulateFault);
}
