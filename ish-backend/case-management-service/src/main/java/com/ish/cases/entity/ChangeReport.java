package com.ish.cases.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "change_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChangeReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "change_uuid", nullable = false, unique = true, length = 36)
    private String changeUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", nullable = false, length = 32)
    private String caseNumber;

    @Column(name = "citizen_username", nullable = false, length = 100)
    private String citizenUsername;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false, length = 35)
    private ChangeType changeType;

    @Column(name = "reported_effective_date", nullable = false)
    private LocalDate reportedEffectiveDate;

    @Column(name = "new_monthly_income", precision = 10, scale = 2)
    private BigDecimal newMonthlyIncome;

    @Column(name = "new_household_size")
    private Integer newHouseholdSize;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "report_status", nullable = false, length = 25)
    private ChangeReportStatus reportStatus = ChangeReportStatus.SUBMITTED;

    @Column(name = "reviewed_by", length = 100)
    private String reviewedBy;

    @Column(name = "review_notes", length = 500)
    private String reviewNotes;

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
