-- =============================================================================
-- ISH Benefit Payment Service - V2 Overpayment Claims & Recoupment Recovery
-- =============================================================================

CREATE TABLE IF NOT EXISTS overpayment_claims (
    id                        BIGINT         NOT NULL AUTO_INCREMENT,
    claim_uuid                VARCHAR(36)    NOT NULL,
    case_number               VARCHAR(32)    NOT NULL,
    citizen_username          VARCHAR(100)   NOT NULL,
    overpayment_reason        VARCHAR(40)    NOT NULL,
    original_overpaid_amount  DECIMAL(10,2)  NOT NULL,
    remaining_balance         DECIMAL(10,2)  NOT NULL,
    monthly_recoupment_cap    DECIMAL(10,2)  NOT NULL,
    claim_status              VARCHAR(25)    NOT NULL DEFAULT 'OPEN',
    created_by                VARCHAR(100)   NOT NULL,
    created_at                DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_claim_uuid (claim_uuid),
    KEY idx_claim_case (case_number),
    KEY idx_claim_citizen (citizen_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
