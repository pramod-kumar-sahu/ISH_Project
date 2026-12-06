package com.ish.verification.provider;

import com.ish.verification.entity.VerificationOutcome;
import com.ish.verification.entity.VerificationRequestStatus;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

/**
 * Normalized response returned by external clearinghouse provider adapters.
 */
@Value
@Builder
public class ProviderResponse {
    VerificationRequestStatus requestStatus;
    VerificationOutcome outcome;
    BigDecimal discrepancyScore;
    String rawResponseJson;
}
