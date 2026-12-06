-- =============================================================================
-- ISH Reporting & Executive Analytics Service - V1 Initial Schema
-- Target: MySQL 8.0 (ish_analytics_db)
-- =============================================================================

CREATE TABLE IF NOT EXISTS daily_program_metrics (
    id                           BIGINT         NOT NULL AUTO_INCREMENT,
    metric_date                  DATE           NOT NULL,
    program_type                 VARCHAR(20)    NOT NULL,
    applications_submitted       INT            NOT NULL DEFAULT 0,
    applications_approved        INT            NOT NULL DEFAULT 0,
    applications_denied          INT            NOT NULL DEFAULT 0,
    avg_processing_days          DECIMAL(5,2)   NOT NULL DEFAULT 0.00,
    total_benefit_disbursed      DECIMAL(14,2)  NOT NULL DEFAULT 0.00,
    expedited_sla_compliance_pct DECIMAL(5,2)   NOT NULL DEFAULT 100.00,
    created_at                   DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_metric_date_program (metric_date, program_type),
    KEY idx_metric_program (program_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS report_export_audit (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    export_uuid  VARCHAR(36)   NOT NULL,
    report_type  VARCHAR(50)   NOT NULL,
    format       VARCHAR(15)   NOT NULL,
    row_count    INT           NOT NULL DEFAULT 0,
    exported_by  VARCHAR(100)  NOT NULL,
    created_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_export_uuid (export_uuid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
