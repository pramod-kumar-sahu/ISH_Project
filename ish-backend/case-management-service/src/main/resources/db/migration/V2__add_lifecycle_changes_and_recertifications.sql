-- =============================================================================
-- ISH Case Management Service - V2 Change Reporting & Recertifications
-- =============================================================================

CREATE TABLE IF NOT EXISTS change_reports (
    id                       BIGINT         NOT NULL AUTO_INCREMENT,
    change_uuid              VARCHAR(36)    NOT NULL,
    case_number              VARCHAR(32)    NOT NULL,
    citizen_username         VARCHAR(100)   NOT NULL,
    change_type              VARCHAR(35)    NOT NULL,
    reported_effective_date  DATE           NOT NULL,
    new_monthly_income       DECIMAL(10,2)  NULL,
    new_household_size       INT            NULL,
    description              VARCHAR(500)   NOT NULL,
    report_status            VARCHAR(25)    NOT NULL DEFAULT 'SUBMITTED',
    reviewed_by              VARCHAR(100)   NULL,
    review_notes             VARCHAR(500)   NULL,
    created_at               DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at               DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_change_uuid (change_uuid),
    KEY idx_change_case (case_number),
    KEY idx_change_citizen (citizen_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recertifications (
    id                            BIGINT         NOT NULL AUTO_INCREMENT,
    recert_uuid                   VARCHAR(36)    NOT NULL,
    case_number                   VARCHAR(32)    NOT NULL,
    citizen_username              VARCHAR(100)   NOT NULL,
    current_end_date              DATE           NOT NULL,
    self_attested_income          DECIMAL(10,2)  NOT NULL,
    household_size                INT            NOT NULL,
    proposed_monthly_benefit      DECIMAL(10,2)  NULL,
    status                        VARCHAR(25)    NOT NULL DEFAULT 'SUBMITTED',
    processed_by                  VARCHAR(100)   NULL,
    new_certification_start_date  DATE           NULL,
    new_certification_end_date    DATE           NULL,
    created_at                    DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_recert_uuid (recert_uuid),
    KEY idx_recert_case (case_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
