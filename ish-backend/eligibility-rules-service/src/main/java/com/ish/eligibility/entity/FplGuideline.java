package com.ish.eligibility.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "fpl_guidelines")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FplGuideline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "effective_year", nullable = false)
    private int effectiveYear;

    @Column(name = "household_size", nullable = false)
    private int householdSize;

    @Column(name = "annual_fpl_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal annualFplAmount;

    @Column(name = "monthly_fpl_100", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyFpl100;

    @Column(name = "monthly_fpl_130", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyFpl130;

    @Column(name = "monthly_fpl_138", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyFpl138;

    @Column(name = "monthly_fpl_200", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyFpl200;

    @Column(name = "max_snap_allotment", nullable = false, precision = 10, scale = 2)
    private BigDecimal maxSnapAllotment;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
