package com.ish.analytics.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_export_audit")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportExportAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "export_uuid", nullable = false, unique = true, length = 36)
    private String exportUuid = UUID.randomUUID().toString();

    @Column(name = "report_type", nullable = false, length = 50)
    private String reportType;

    @Column(name = "format", nullable = false, length = 15)
    private String format;

    @Column(name = "row_count", nullable = false)
    private int rowCount;

    @Column(name = "exported_by", nullable = false, length = 100)
    private String exportedBy;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
