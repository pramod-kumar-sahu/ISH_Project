package com.ish.payment.dto.request;

import com.ish.payment.entity.LedgerEntryType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IssueLedgerTransactionRequest {

    @NotBlank(message = "Case number is required")
    @Size(max = 32)
    private String caseNumber;

    @NotBlank(message = "Idempotency key is required")
    @Size(max = 80)
    private String idempotencyKey;

    @Builder.Default
    private LedgerEntryType entryType = LedgerEntryType.CREDIT_ISSUED;

    @NotNull
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotBlank
    @Size(max = 20)
    private String billingPeriod;

    @Size(max = 64)
    private String referenceCode;
}
