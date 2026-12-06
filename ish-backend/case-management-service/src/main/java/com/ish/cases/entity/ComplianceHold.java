package com.ish.cases.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "compliance_holds")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComplianceHold {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "hold_uuid", nullable = false, unique = true, length = 36)
    private String holdUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", nullable = false, length = 32)
    private String caseNumber;

    @Column(name = "hold_type", nullable = false, length = 40)
    private String holdType;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Builder.Default
    @Column(name = "active_hold", nullable = false)
    private boolean activeHold = true;

    @Column(name = "placed_by", nullable = false, length = 100)
    private String placedBy;

    @Column(name = "released_by", length = 100)
    private String releasedBy;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "released_at")
    private Instant releasedAt;
}
