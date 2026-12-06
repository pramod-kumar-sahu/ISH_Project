package com.ish.payment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payout_batches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayoutBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "batch_uuid", nullable = false, unique = true, length = 36)
    private String batchUuid = UUID.randomUUID().toString();

    @Column(name = "batch_number", nullable = false, unique = true, length = 32)
    private String batchNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "program_type", nullable = false, length = 20)
    private ProgramType programType;

    @Column(name = "billing_period", nullable = false, length = 20)
    private String billingPeriod;

    @Column(name = "total_cases_processed", nullable = false)
    private int totalCasesProcessed;

    @Column(name = "total_amount_disbursed", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmountDisbursed;

    @Column(name = "executed_by", nullable = false, length = 100)
    private String executedBy;

    @Builder.Default
    @Column(name = "status", nullable = false, length = 20)
    private String status = "COMPLETED";

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
