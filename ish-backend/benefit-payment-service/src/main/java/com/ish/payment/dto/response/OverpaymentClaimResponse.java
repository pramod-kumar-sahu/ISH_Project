package com.ish.payment.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OverpaymentClaimResponse {

    private String claimUuid;
    private String caseNumber;
    private String citizenUsername;
    private String overpaymentReason;
    private BigDecimal originalOverpaidAmount;
    private BigDecimal remainingBalance;
    private BigDecimal monthlyRecoupmentCap;
    private String claimStatus;
    private String createdBy;
    private Instant createdAt;
}
