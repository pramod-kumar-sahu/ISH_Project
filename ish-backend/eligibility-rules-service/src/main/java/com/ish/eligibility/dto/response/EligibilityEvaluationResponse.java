package com.ish.eligibility.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EligibilityEvaluationResponse {

    private String applicationNumber;
    private boolean simulation;
    private int fplYear;
    private BigDecimal totalMonthlyBenefit;
    private boolean supervisorApprovalRequired;
    @Builder.Default
    private List<ProgramDeterminationResponse> determinations = new ArrayList<>();
    private Instant evaluatedAt;
}
