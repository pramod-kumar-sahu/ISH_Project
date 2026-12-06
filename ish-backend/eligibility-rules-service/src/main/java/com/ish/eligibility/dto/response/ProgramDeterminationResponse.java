package com.ish.eligibility.dto.response;

import com.ish.eligibility.entity.DeterminationResult;
import com.ish.eligibility.entity.ProgramType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramDeterminationResponse {

    private String determinationUuid;
    private String applicationNumber;
    private ProgramType programType;
    private DeterminationResult determinationResult;
    private int householdSize;
    private BigDecimal grossMonthlyIncome;
    private BigDecimal netMonthlyIncome;
    private BigDecimal countableAssets;
    private BigDecimal calculatedMonthlyBenefit;
    private LocalDate benefitStartDate;
    private LocalDate benefitEndDate;
    private BigDecimal fplPercentageUsed;
    private int ruleVersionApplied;
    @Builder.Default
    private List<RuleStepTrace> ruleExecutionLog = new ArrayList<>();
    @Builder.Default
    private List<String> denialReasonCodes = new ArrayList<>();
    private String determinedBy;
    private Instant createdAt;
}
