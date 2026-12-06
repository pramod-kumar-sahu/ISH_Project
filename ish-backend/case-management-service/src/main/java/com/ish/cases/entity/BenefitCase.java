package com.ish.cases.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "benefit_cases")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BenefitCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "case_uuid", nullable = false, unique = true, length = 36)
    private String caseUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", nullable = false, unique = true, length = 32)
    private String caseNumber;

    @Column(name = "application_number", nullable = false, length = 32)
    private String applicationNumber;

    @Column(name = "citizen_username", nullable = false, length = 100)
    private String citizenUsername;

    @Column(name = "primary_applicant_name", nullable = false, length = 150)
    private String primaryApplicantName;

    @Enumerated(EnumType.STRING)
    @Column(name = "program_type", nullable = false, length = 20)
    private ProgramType programType;

    @Enumerated(EnumType.STRING)
    @Column(name = "case_status", nullable = false, length = 35)
    private CaseStatus caseStatus;

    @Builder.Default
    @Column(name = "monthly_benefit_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal monthlyBenefitAmount = BigDecimal.ZERO;

    @Column(name = "certification_start_date", nullable = false)
    private LocalDate certificationStartDate;

    @Column(name = "certification_end_date", nullable = false)
    private LocalDate certificationEndDate;

    @Column(name = "next_recertification_date", nullable = false)
    private LocalDate nextRecertificationDate;

    @Column(name = "assigned_caseworker", nullable = false, length = 100)
    private String assignedCaseworker;

    @Column(name = "certified_by", length = 100)
    private String certifiedBy;

    @Column(name = "approved_by_supervisor", length = 100)
    private String approvedBySupervisor;

    @Builder.Default
    @Column(name = "supervisor_approval_required", nullable = false)
    private boolean supervisorApprovalRequired = false;

    @Column(name = "supervisor_decision_notes", length = 500)
    private String supervisorDecisionNotes;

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
