package com.ish.analytics.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "daily_program_metrics")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyProgramMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "metric_date", nullable = false)
    private LocalDate metricDate;

    @Column(name = "program_type", nullable = false, length = 20)
    private String programType;

    @Builder.Default
    @Column(name = "applications_submitted", nullable = false)
    private int applicationsSubmitted = 0;

    @Builder.Default
    @Column(name = "applications_approved", nullable = false)
    private int applicationsApproved = 0;

    @Builder.Default
    @Column(name = "applications_denied", nullable = false)
    private int applicationsDenied = 0;

    @Builder.Default
    @Column(name = "avg_processing_days", nullable = false, precision = 5, scale = 2)
    private BigDecimal avgProcessingDays = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "total_benefit_disbursed", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalBenefitDisbursed = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "expedited_sla_compliance_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal expeditedSlaCompliancePct = new BigDecimal("100.00");

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
