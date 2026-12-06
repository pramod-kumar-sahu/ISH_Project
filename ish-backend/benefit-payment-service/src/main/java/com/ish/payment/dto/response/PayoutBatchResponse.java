package com.ish.payment.dto.response;

import com.ish.payment.entity.ProgramType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayoutBatchResponse {

    private String batchUuid;
    private String batchNumber;
    private ProgramType programType;
    private String billingPeriod;
    private int totalCasesProcessed;
    private BigDecimal totalAmountDisbursed;
    private String executedBy;
    private String status;
    private Instant createdAt;
}
