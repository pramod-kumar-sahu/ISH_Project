package com.ish.verification.provider;

public interface IdentityVerificationProvider {
    ProviderResponse verifyIdentity(String maskedSsn, String normalizedSsn, String applicantName, boolean simulateFault);
}
