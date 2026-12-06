package com.ish.eligibility.dto.request;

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
public class UpsertFplGuidelineRequest {

    @Min(2024)
    @Max(2035)
    private int effectiveYear;

    @Min(1)
    @Max(20)
    private int householdSize;

    @NotNull
    @DecimalMin("1000.00")
    private BigDecimal annualFplAmount;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal maxSnapAllotment;
}
