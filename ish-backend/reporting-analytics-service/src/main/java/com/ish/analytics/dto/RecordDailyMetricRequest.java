package com.ish.analytics.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordDailyMetricRequest {

    @NotNull
    private LocalDate metricDate;

    @NotBlank
    private String programType;

    @Min(0)
    private int applicationsSubmitted;

    @Min(0)
    private int applicationsApproved;

    @Min(0)
    private int applicationsDenied;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal avgProcessingDays;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal totalBenefitDisbursed;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal expeditedSlaCompliancePct;
}
