package com.ish.verification.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationReportResponse {
    private String applicationNumber;
    private String overallStatus;
    private BigDecimal maxDiscrepancyScore;
    private boolean manualReviewRequired;
    private List<VerificationCheckResponse> checks;
}
