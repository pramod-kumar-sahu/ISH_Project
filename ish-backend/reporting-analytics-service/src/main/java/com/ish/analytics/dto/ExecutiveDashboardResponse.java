package com.ish.analytics.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExecutiveDashboardResponse {

    private int totalApplicationsSubmitted;
    private int totalApplicationsApproved;
    private int totalApplicationsDenied;
    private BigDecimal overallApprovalRatePercent;
    private BigDecimal totalBenefitsDisbursed;
    private BigDecimal overallAvgProcessingDays;
    private BigDecimal overallSlaCompliancePercent;
    private List<ProgramKpiBreakdown> programBreakdown;
    private List<DailyMetricRow> timeSeries;
}
