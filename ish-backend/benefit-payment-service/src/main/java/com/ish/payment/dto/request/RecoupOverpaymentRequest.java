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
public class RecoupOverpaymentRequest {

    @NotBlank
    @Size(max = 80)
    private String idempotencyKey;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal recoupAmount;

    @NotBlank
    @Size(max = 20)
    private String billingPeriod;
}
