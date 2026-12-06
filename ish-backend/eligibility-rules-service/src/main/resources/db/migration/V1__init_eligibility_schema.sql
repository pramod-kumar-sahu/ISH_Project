-- =============================================================================
-- ISH Eligibility & Rules Engine Service - V1 Initial Schema
-- Target: MySQL 8.0 (ish_eligibility_db)
-- =============================================================================

CREATE TABLE IF NOT EXISTS fpl_guidelines (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    effective_year      INT            NOT NULL,
    household_size      INT            NOT NULL,
    annual_fpl_amount   DECIMAL(12,2)  NOT NULL,
    monthly_fpl_100     DECIMAL(12,2)  NOT NULL,
    monthly_fpl_130     DECIMAL(12,2)  NOT NULL,
    monthly_fpl_138     DECIMAL(12,2)  NOT NULL,
    monthly_fpl_200     DECIMAL(12,2)  NOT NULL,
    max_snap_allotment  DECIMAL(10,2)  NOT NULL,
    created_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_fpl_year_size (effective_year, household_size)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS rule_configurations (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    rule_key              VARCHAR(100)  NOT NULL,
    program_type          VARCHAR(20)   NOT NULL,
    version_number        INT           NOT NULL DEFAULT 1,
    effective_from        DATE          NOT NULL,
    effective_to          DATE          NULL,
    rule_expression_json  JSON          NOT NULL,
    description           VARCHAR(255)  NULL,
    is_active             BOOLEAN       NOT NULL DEFAULT TRUE,
    created_by_user_id    VARCHAR(36)   NOT NULL,
    created_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_rule_key_active (rule_key, is_active),
    KEY idx_rule_program (program_type, is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS eligibility_determinations (
    id                          BIGINT         NOT NULL AUTO_INCREMENT,
    determination_uuid          VARCHAR(36)    NOT NULL,
    application_number          VARCHAR(32)    NOT NULL,
    program_type                VARCHAR(20)    NOT NULL,
    household_size              INT            NOT NULL,
    gross_monthly_income        DECIMAL(12,2)  NOT NULL,
    net_monthly_income          DECIMAL(12,2)  NOT NULL,
    countable_assets            DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    determination_result        VARCHAR(30)    NOT NULL,
    calculated_monthly_benefit  DECIMAL(10,2)  NOT NULL DEFAULT 0.00,
    benefit_start_date          DATE           NULL,
    benefit_end_date            DATE           NULL,
    fpl_percentage_used         DECIMAL(6,2)   NOT NULL DEFAULT 0.00,
    rule_version_applied        INT            NOT NULL,
    rule_execution_log          JSON           NOT NULL,
    denial_reason_codes         JSON           NULL,
    determined_by               VARCHAR(100)   NOT NULL,
    created_at                  DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_elig_uuid (determination_uuid),
    KEY idx_elig_app_program (application_number, program_type),
    KEY idx_elig_result (determination_result)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS outbox_events (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    event_id      VARCHAR(36)  NOT NULL,
    topic         VARCHAR(150) NOT NULL,
    aggregate_id  VARCHAR(64)  NOT NULL,
    event_type    VARCHAR(80)  NOT NULL,
    payload       LONGTEXT     NOT NULL,
    published     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_elig_outbox_event_id (event_id),
    KEY idx_elig_outbox_published (published, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
