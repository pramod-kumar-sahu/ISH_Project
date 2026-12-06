package com.ish.payment.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOverpaymentClaimRequest {

    @NotBlank
    @Size(max = 32)
    private String caseNumber;

    @NotBlank
    @Size(max = 40)
    private String overpaymentReason;

    @NotNull
    @DecimalMin("1.00")
    private BigDecimal overpaidAmount;

    @DecimalMin("1.00")
    private BigDecimal monthlyRecoupmentCap;
}
