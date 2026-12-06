package com.ish.cases.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "case_notes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaseNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "note_uuid", nullable = false, unique = true, length = 36)
    private String noteUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", nullable = false, length = 32)
    private String caseNumber;

    @Column(name = "author_username", nullable = false, length = 100)
    private String authorUsername;

    @Column(name = "author_role", nullable = false, length = 50)
    private String authorRole;

    @Builder.Default
    @Column(name = "note_type", nullable = false, length = 30)
    private String noteType = "GENERAL";

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
