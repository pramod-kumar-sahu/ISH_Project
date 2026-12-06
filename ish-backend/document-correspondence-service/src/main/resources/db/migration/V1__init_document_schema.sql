-- =============================================================================
-- ISH Document & Correspondence Service - V1 Initial Schema
-- Target: MySQL 8.0 (ish_document_db)
-- =============================================================================

CREATE TABLE IF NOT EXISTS document_metadata (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    document_uuid        VARCHAR(36)   NOT NULL,
    application_number   VARCHAR(32)   NULL,
    case_number          VARCHAR(32)   NULL,
    citizen_username     VARCHAR(100)  NOT NULL,
    document_type        VARCHAR(40)   NOT NULL,
    original_filename    VARCHAR(255)  NOT NULL,
    content_type         VARCHAR(120)  NOT NULL,
    file_size_bytes      BIGINT        NOT NULL,
    sha256_checksum      VARCHAR(64)   NOT NULL,
    storage_path         VARCHAR(500)  NOT NULL,
    verification_status  VARCHAR(25)   NOT NULL DEFAULT 'UPLOADED',
    reviewed_by          VARCHAR(100)  NULL,
    review_notes         VARCHAR(500)  NULL,
    uploaded_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at           DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_doc_uuid (document_uuid),
    KEY idx_doc_citizen (citizen_username),
    KEY idx_doc_app (application_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS correspondence_notices (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    notice_uuid         VARCHAR(36)   NOT NULL,
    case_number         VARCHAR(32)   NULL,
    application_number  VARCHAR(32)   NULL,
    citizen_username    VARCHAR(100)  NOT NULL,
    template_code       VARCHAR(40)   NOT NULL,
    subject             VARCHAR(200)  NOT NULL,
    body_rendered       TEXT          NOT NULL,
    delivery_channel    VARCHAR(25)   NOT NULL DEFAULT 'PORTAL_INBOX',
    delivery_status     VARCHAR(25)   NOT NULL DEFAULT 'DELIVERED',
    read_at             DATETIME(6)   NULL,
    dispatched_by       VARCHAR(100)  NOT NULL,
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_notice_uuid (notice_uuid),
    KEY idx_notice_citizen (citizen_username, delivery_status)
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
    UNIQUE KEY uk_doc_outbox_event_id (event_id),
    KEY idx_doc_outbox_published (published, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
