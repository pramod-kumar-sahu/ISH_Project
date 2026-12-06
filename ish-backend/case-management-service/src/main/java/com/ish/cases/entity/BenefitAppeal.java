package com.ish.cases.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "appeals")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BenefitAppeal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "appeal_uuid", nullable = false, unique = true, length = 36)
    private String appealUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", nullable = false, length = 32)
    private String caseNumber;

    @Column(name = "citizen_username", nullable = false, length = 100)
    private String citizenUsername;

    @Column(name = "appeal_reason", nullable = false, length = 500)
    private String appealReason;

    @Column(name = "disputed_decision", nullable = false, length = 120)
    private String disputedDecision;

    @Column(name = "hearing_officer", length = 100)
    private String hearingOfficer;

    @Column(name = "hearing_scheduled_at")
    private Instant hearingScheduledAt;

    @Builder.Default
    @Column(name = "appeal_status", nullable = false, length = 40)
    private String appealStatus = "FILED";

    @Column(name = "ruling_notes", length = 600)
    private String rulingNotes;

    @Column(name = "decided_at")
    private Instant decidedAt;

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
