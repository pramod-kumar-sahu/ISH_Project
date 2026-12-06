package com.ish.payment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "overpayment_claims")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OverpaymentClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "claim_uuid", nullable = false, unique = true, length = 36)
    private String claimUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", nullable = false, length = 32)
    private String caseNumber;

    @Column(name = "citizen_username", nullable = false, length = 100)
    private String citizenUsername;

    @Column(name = "overpayment_reason", nullable = false, length = 40)
    private String overpaymentReason;

    @Column(name = "original_overpaid_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal originalOverpaidAmount;

    @Column(name = "remaining_balance", nullable = false, precision = 10, scale = 2)
    private BigDecimal remainingBalance;

    @Column(name = "monthly_recoupment_cap", nullable = false, precision = 10, scale = 2)
    private BigDecimal monthlyRecoupmentCap;

    @Builder.Default
    @Column(name = "claim_status", nullable = false, length = 25)
    private String claimStatus = "OPEN";

    @Column(name = "created_by", nullable = false, length = 100)
    private String createdBy;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Builder.Default
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
