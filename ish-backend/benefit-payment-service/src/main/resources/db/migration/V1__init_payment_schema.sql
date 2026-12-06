-- =============================================================================
-- ISH Benefit Payment & EBT Ledger Service - V1 Initial Schema
-- Target: MySQL 8.0 (ish_payment_db)
-- =============================================================================

CREATE TABLE IF NOT EXISTS benefit_accounts (
    id                 BIGINT         NOT NULL AUTO_INCREMENT,
    account_uuid       VARCHAR(36)    NOT NULL,
    case_number        VARCHAR(32)    NOT NULL,
    citizen_username   VARCHAR(100)   NOT NULL,
    program_type       VARCHAR(20)    NOT NULL,
    ebt_card_last4     VARCHAR(4)     NOT NULL,
    payment_channel    VARCHAR(20)    NOT NULL DEFAULT 'EBT_CARD',
    monthly_authorized DECIMAL(10,2)  NOT NULL DEFAULT 0.00,
    current_balance    DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    account_status     VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    created_at         DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_acc_uuid (account_uuid),
    UNIQUE KEY uk_acc_case (case_number),
    KEY idx_acc_citizen (citizen_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payment_transactions (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    transaction_uuid  VARCHAR(36)    NOT NULL,
    idempotency_key   VARCHAR(80)    NOT NULL,
    case_number       VARCHAR(32)    NOT NULL,
    citizen_username  VARCHAR(100)   NOT NULL,
    program_type      VARCHAR(20)    NOT NULL,
    entry_type        VARCHAR(25)    NOT NULL,
    amount            DECIMAL(10,2)  NOT NULL,
    balance_after     DECIMAL(12,2)  NOT NULL,
    payment_channel   VARCHAR(20)    NOT NULL,
    billing_period    VARCHAR(20)    NOT NULL,
    status            VARCHAR(20)    NOT NULL DEFAULT 'COMPLETED',
    reference_code    VARCHAR(64)    NULL,
    authorized_by     VARCHAR(100)   NOT NULL,
    created_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_txn_uuid (transaction_uuid),
    UNIQUE KEY uk_txn_idempotency (idempotency_key),
    KEY idx_txn_case (case_number),
    KEY idx_txn_citizen (citizen_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payout_batches (
    id                      BIGINT         NOT NULL AUTO_INCREMENT,
    batch_uuid              VARCHAR(36)    NOT NULL,
    batch_number            VARCHAR(32)    NOT NULL,
    program_type            VARCHAR(20)    NOT NULL,
    billing_period          VARCHAR(20)    NOT NULL,
    total_cases_processed   INT            NOT NULL DEFAULT 0,
    total_amount_disbursed  DECIMAL(14,2)  NOT NULL DEFAULT 0.00,
    executed_by             VARCHAR(100)   NOT NULL,
    status                  VARCHAR(20)    NOT NULL DEFAULT 'COMPLETED',
    created_at              DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_uuid (batch_uuid),
    UNIQUE KEY uk_batch_number (batch_number)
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
    UNIQUE KEY uk_pay_outbox_event_id (event_id),
    KEY idx_pay_outbox_published (published, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
