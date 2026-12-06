package com.ish.cases.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "recertifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Recertification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "recert_uuid", nullable = false, unique = true, length = 36)
    private String recertUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", nullable = false, length = 32)
    private String caseNumber;

    @Column(name = "citizen_username", nullable = false, length = 100)
    private String citizenUsername;

    @Column(name = "current_end_date", nullable = false)
    private LocalDate currentEndDate;

    @Column(name = "self_attested_income", nullable = false, precision = 10, scale = 2)
    private BigDecimal selfAttestedIncome;

    @Column(name = "household_size", nullable = false)
    private int householdSize;

    @Column(name = "proposed_monthly_benefit", precision = 10, scale = 2)
    private BigDecimal proposedMonthlyBenefit;

    @Builder.Default
    @Column(name = "status", nullable = false, length = 25)
    private String status = "SUBMITTED";

    @Column(name = "processed_by", length = 100)
    private String processedBy;

    @Column(name = "new_certification_start_date")
    private LocalDate newCertificationStartDate;

    @Column(name = "new_certification_end_date")
    private LocalDate newCertificationEndDate;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
