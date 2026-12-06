package com.ish.payment.dto.response;

import com.ish.payment.entity.LedgerEntryType;
import com.ish.payment.entity.PaymentChannel;
import com.ish.payment.entity.ProgramType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransactionResponse {

    private String transactionUuid;
    private String idempotencyKey;
    private String caseNumber;
    private String citizenUsername;
    private ProgramType programType;
    private LedgerEntryType entryType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private PaymentChannel paymentChannel;
    private String billingPeriod;
    private String status;
    private String referenceCode;
    private String authorizedBy;
    private boolean idempotentReplay;
    private Instant createdAt;
}
