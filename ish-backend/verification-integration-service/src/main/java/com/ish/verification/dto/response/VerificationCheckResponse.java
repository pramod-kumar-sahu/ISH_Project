package com.ish.verification.dto.response;

import com.ish.verification.entity.VerificationOutcome;
import com.ish.verification.entity.VerificationRequestStatus;
import com.ish.verification.entity.VerificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationCheckResponse {
    private String requestUuid;
    private String applicationNumber;
    private String memberUuid;
    private String applicantName;
    private String ssnMasked;
    private VerificationType verificationType;
    private VerificationRequestStatus status;
    private VerificationOutcome outcome;
    private BigDecimal discrepancyScore;
    private String rawExternalResponse;
    private String caseworkerNotes;
    private String overriddenBy;
    private Instant overriddenAt;
    private Instant requestTimestamp;
    private Instant responseTimestamp;
}
