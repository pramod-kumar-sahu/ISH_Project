package com.ish.cases.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "qa_audits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QaAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "audit_uuid", nullable = false, unique = true, length = 36)
    private String auditUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", nullable = false, length = 32)
    private String caseNumber;

    @Column(name = "auditor_username", nullable = false, length = 100)
    private String auditorUsername;

    @Column(name = "accuracy_score", nullable = false)
    private int accuracyScore;

    @Column(name = "defect_category", length = 80)
    private String defectCategory;

    @Column(name = "findings", nullable = false, length = 600)
    private String findings;

    @Builder.Default
    @Column(name = "remediation_required", nullable = false)
    private boolean remediationRequired = false;

    @Builder.Default
    @Column(name = "audit_status", nullable = false, length = 30)
    private String auditStatus = "PASSED";

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
