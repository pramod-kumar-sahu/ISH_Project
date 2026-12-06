package com.ish.cases.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitRecertificationRequest {

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal selfAttestedIncome;

    @Min(1)
    @Max(20)
    private int householdSize;
}
