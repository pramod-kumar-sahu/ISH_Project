package com.ish.analytics.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyMetricRow {

    private LocalDate metricDate;
    private String programType;
    private int applicationsSubmitted;
    private int applicationsApproved;
    private int applicationsDenied;
    private BigDecimal avgProcessingDays;
    private BigDecimal totalBenefitDisbursed;
    private BigDecimal expeditedSlaCompliancePct;
}
