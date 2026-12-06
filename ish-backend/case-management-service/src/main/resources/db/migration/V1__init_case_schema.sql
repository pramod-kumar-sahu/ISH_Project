-- =============================================================================
-- ISH Case Management & Workload Service - V1 Initial Schema
-- Target: MySQL 8.0 (ish_case_db)
-- =============================================================================

CREATE TABLE IF NOT EXISTS benefit_cases (
    id                          BIGINT         NOT NULL AUTO_INCREMENT,
    case_uuid                   VARCHAR(36)    NOT NULL,
    case_number                 VARCHAR(32)    NOT NULL,
    application_number          VARCHAR(32)    NOT NULL,
    citizen_username            VARCHAR(100)   NOT NULL,
    primary_applicant_name      VARCHAR(150)   NOT NULL,
    program_type                VARCHAR(20)    NOT NULL,
    case_status                 VARCHAR(35)    NOT NULL,
    monthly_benefit_amount      DECIMAL(10,2)  NOT NULL DEFAULT 0.00,
    certification_start_date    DATE           NOT NULL,
    certification_end_date      DATE           NOT NULL,
    next_recertification_date   DATE           NOT NULL,
    assigned_caseworker         VARCHAR(100)   NOT NULL,
    certified_by                VARCHAR(100)   NULL,
    approved_by_supervisor      VARCHAR(100)   NULL,
    supervisor_approval_required BOOLEAN       NOT NULL DEFAULT FALSE,
    supervisor_decision_notes   VARCHAR(500)   NULL,
    created_at                  DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                  DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_case_uuid (case_uuid),
    UNIQUE KEY uk_case_number (case_number),
    KEY idx_case_app_no (application_number),
    KEY idx_case_status (case_status),
    KEY idx_case_citizen (citizen_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS case_tasks (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    task_uuid       VARCHAR(36)   NOT NULL,
    case_number     VARCHAR(32)   NOT NULL,
    task_type       VARCHAR(40)   NOT NULL,
    title           VARCHAR(160)  NOT NULL,
    description     VARCHAR(500)  NULL,
    priority        VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
    task_status     VARCHAR(25)   NOT NULL DEFAULT 'OPEN',
    assigned_to     VARCHAR(100)  NOT NULL,
    due_date        DATE          NOT NULL,
    completed_by    VARCHAR(100)  NULL,
    completed_at    DATETIME(6)   NULL,
    created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_task_uuid (task_uuid),
    KEY idx_task_assignee_status (assigned_to, task_status),
    KEY idx_task_case_no (case_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS case_notes (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    note_uuid        VARCHAR(36)   NOT NULL,
    case_number      VARCHAR(32)   NOT NULL,
    author_username  VARCHAR(100)  NOT NULL,
    author_role      VARCHAR(50)   NOT NULL,
    note_type        VARCHAR(30)   NOT NULL DEFAULT 'GENERAL',
    content          TEXT          NOT NULL,
    created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_note_uuid (note_uuid),
    KEY idx_note_case_no (case_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS appointments (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    appointment_uuid     VARCHAR(36)   NOT NULL,
    case_number          VARCHAR(32)   NOT NULL,
    citizen_username     VARCHAR(100)  NOT NULL,
    caseworker_username  VARCHAR(100)  NOT NULL,
    appointment_type     VARCHAR(40)   NOT NULL,
    channel              VARCHAR(20)   NOT NULL DEFAULT 'PHONE',
    scheduled_at         DATETIME(6)   NOT NULL,
    status               VARCHAR(25)   NOT NULL DEFAULT 'SCHEDULED',
    meeting_notes        VARCHAR(500)  NULL,
    created_at           DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at           DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_appt_uuid (appointment_uuid),
    KEY idx_appt_case_no (case_number),
    KEY idx_appt_citizen (citizen_username)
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
    UNIQUE KEY uk_case_outbox_event_id (event_id),
    KEY idx_case_outbox_published (published, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
