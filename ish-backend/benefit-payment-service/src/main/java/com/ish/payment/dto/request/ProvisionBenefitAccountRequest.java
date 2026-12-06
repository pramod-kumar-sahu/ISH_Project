package com.ish.payment.dto.request;

import com.ish.payment.entity.PaymentChannel;
import com.ish.payment.entity.ProgramType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProvisionBenefitAccountRequest {

    @NotBlank
    @Size(max = 32)
    private String caseNumber;

    @NotBlank
    @Size(max = 100)
    private String citizenUsername;

    @NotNull
    private ProgramType programType;

    @Builder.Default
    private PaymentChannel paymentChannel = PaymentChannel.EBT_CARD;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal monthlyAuthorized;
}
