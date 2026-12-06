package com.ish.cases.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "support_tickets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupportTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "ticket_uuid", nullable = false, unique = true, length = 36)
    private String ticketUuid = UUID.randomUUID().toString();

    @Column(name = "citizen_username", nullable = false, length = 100)
    private String citizenUsername;

    @Column(name = "case_number", length = 32)
    private String caseNumber;

    @Column(name = "category", nullable = false, length = 40)
    private String category;

    @Column(name = "subject", nullable = false, length = 160)
    private String subject;

    @Column(name = "description", nullable = false, length = 600)
    private String description;

    @Builder.Default
    @Column(name = "priority", nullable = false, length = 20)
    private String priority = "MEDIUM";

    @Builder.Default
    @Column(name = "ticket_status", nullable = false, length = 25)
    private String ticketStatus = "OPEN";

    @Column(name = "assigned_agent", length = 100)
    private String assignedAgent;

    @Column(name = "resolution_notes", length = 500)
    private String resolutionNotes;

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
