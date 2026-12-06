-- =============================================================================
-- ISH Case Management Service - V3 Appeals, QA Audits, Compliance & Support
-- =============================================================================

CREATE TABLE IF NOT EXISTS appeals (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    appeal_uuid           VARCHAR(36)   NOT NULL,
    case_number           VARCHAR(32)   NOT NULL,
    citizen_username      VARCHAR(100)  NOT NULL,
    appeal_reason         VARCHAR(500)  NOT NULL,
    disputed_decision     VARCHAR(120)  NOT NULL,
    hearing_officer       VARCHAR(100)  NULL,
    hearing_scheduled_at  DATETIME(6)   NULL,
    appeal_status         VARCHAR(40)   NOT NULL DEFAULT 'FILED',
    ruling_notes          VARCHAR(600)  NULL,
    decided_at            DATETIME(6)   NULL,
    created_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_appeal_uuid (appeal_uuid),
    KEY idx_appeal_case (case_number),
    KEY idx_appeal_citizen (citizen_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS qa_audits (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    audit_uuid            VARCHAR(36)   NOT NULL,
    case_number           VARCHAR(32)   NOT NULL,
    auditor_username      VARCHAR(100)  NOT NULL,
    accuracy_score        INT           NOT NULL,
    defect_category       VARCHAR(80)   NULL,
    findings              VARCHAR(600)  NOT NULL,
    remediation_required  BOOLEAN       NOT NULL DEFAULT FALSE,
    audit_status          VARCHAR(30)   NOT NULL DEFAULT 'PASSED',
    created_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_qa_uuid (audit_uuid),
    KEY idx_qa_case (case_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS compliance_holds (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    hold_uuid    VARCHAR(36)   NOT NULL,
    case_number  VARCHAR(32)   NOT NULL,
    hold_type    VARCHAR(40)   NOT NULL,
    reason       VARCHAR(500)  NOT NULL,
    active_hold  BOOLEAN       NOT NULL DEFAULT TRUE,
    placed_by    VARCHAR(100)  NOT NULL,
    released_by  VARCHAR(100)  NULL,
    created_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    released_at  DATETIME(6)   NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_hold_uuid (hold_uuid),
    KEY idx_hold_case (case_number, active_hold)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS support_tickets (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    ticket_uuid       VARCHAR(36)   NOT NULL,
    citizen_username  VARCHAR(100)  NOT NULL,
    case_number       VARCHAR(32)   NULL,
    category          VARCHAR(40)   NOT NULL,
    subject           VARCHAR(160)  NOT NULL,
    description       VARCHAR(600)  NOT NULL,
    priority          VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
    ticket_status     VARCHAR(25)   NOT NULL DEFAULT 'OPEN',
    assigned_agent    VARCHAR(100)  NULL,
    resolution_notes  VARCHAR(500)  NULL,
    created_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_ticket_uuid (ticket_uuid),
    KEY idx_ticket_citizen (citizen_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
