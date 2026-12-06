package com.ish.eligibility.dto.request;

import com.ish.eligibility.entity.ProgramType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluateEligibilityRequest {

    @NotBlank(message = "Application number is required")
    @Size(max = 32)
    private String applicationNumber;

    @NotEmpty(message = "At least one program must be specified")
    private List<ProgramType> programs;

    @Min(value = 1, message = "Household size must be at least 1")
    @Max(value = 20, message = "Household size cannot exceed 20")
    private int householdSize;

    @Min(value = 0, message = "Dependent children count cannot be negative")
    @Builder.Default
    private int dependentChildrenCount = 0;

    @NotNull(message = "Gross monthly earned income is required")
    @DecimalMin(value = "0.00")
    @Builder.Default
    private BigDecimal grossEarnedMonthlyIncome = BigDecimal.ZERO;

    @NotNull(message = "Gross monthly unearned income is required")
    @DecimalMin(value = "0.00")
    @Builder.Default
    private BigDecimal unearnedMonthlyIncome = BigDecimal.ZERO;

    @NotNull(message = "Monthly shelter expense is required")
    @DecimalMin(value = "0.00")
    @Builder.Default
    private BigDecimal monthlyShelterExpense = BigDecimal.ZERO;

    @NotNull(message = "Countable assets amount is required")
    @DecimalMin(value = "0.00")
    @Builder.Default
    private BigDecimal countableAssets = BigDecimal.ZERO;

    @Builder.Default
    private boolean elderlyOrDisabledPresent = false;

    @Builder.Default
    private boolean verificationPending = false;

    @Min(2024)
    @Max(2035)
    @Builder.Default
    private int fplYear = 2026;
}
