package com.ish.eligibility.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "eligibility_determinations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EligibilityDetermination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "determination_uuid", nullable = false, unique = true, length = 36)
    private String determinationUuid = UUID.randomUUID().toString();

    @Column(name = "application_number", nullable = false, length = 32)
    private String applicationNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "program_type", nullable = false, length = 20)
    private ProgramType programType;

    @Column(name = "household_size", nullable = false)
    private int householdSize;

    @Column(name = "gross_monthly_income", nullable = false, precision = 12, scale = 2)
    private BigDecimal grossMonthlyIncome;

    @Column(name = "net_monthly_income", nullable = false, precision = 12, scale = 2)
    private BigDecimal netMonthlyIncome;

    @Builder.Default
    @Column(name = "countable_assets", nullable = false, precision = 12, scale = 2)
    private BigDecimal countableAssets = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "determination_result", nullable = false, length = 30)
    private DeterminationResult determinationResult;

    @Builder.Default
    @Column(name = "calculated_monthly_benefit", nullable = false, precision = 10, scale = 2)
    private BigDecimal calculatedMonthlyBenefit = BigDecimal.ZERO;

    @Column(name = "benefit_start_date")
    private LocalDate benefitStartDate;

    @Column(name = "benefit_end_date")
    private LocalDate benefitEndDate;

    @Builder.Default
    @Column(name = "fpl_percentage_used", nullable = false, precision = 6, scale = 2)
    private BigDecimal fplPercentageUsed = BigDecimal.ZERO;

    @Column(name = "rule_version_applied", nullable = false)
    private int ruleVersionApplied;

    @Column(name = "rule_execution_log", nullable = false, columnDefinition = "json")
    private String ruleExecutionLog;

    @Column(name = "denial_reason_codes", columnDefinition = "json")
    private String denialReasonCodes;

    @Column(name = "determined_by", nullable = false, length = 100)
    private String determinedBy;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
