package com.ish.analytics.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramKpiBreakdown {

    private String programType;
    private int submitted;
    private int approved;
    private int denied;
    private BigDecimal totalDisbursed;
    private BigDecimal avgProcessingDays;
    private BigDecimal slaCompliancePct;
}
