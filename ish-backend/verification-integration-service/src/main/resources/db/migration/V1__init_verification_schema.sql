-- ============================================================================
-- V1__init_verification_schema.sql
-- Initial Schema Migration for verification-integration-service (ish_verification_db)
-- ============================================================================

CREATE TABLE IF NOT EXISTS verification_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_uuid VARCHAR(36) UNIQUE NOT NULL,
    application_number VARCHAR(30) NOT NULL,
    member_uuid VARCHAR(36) NOT NULL,
    applicant_name VARCHAR(200) NOT NULL,
    ssn_masked VARCHAR(11) NOT NULL,
    verification_type VARCHAR(50) NOT NULL,
    request_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    response_timestamp TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL,
    retry_count INT DEFAULT 0 NOT NULL,
    correlation_id VARCHAR(64) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_verif_app_num ON verification_requests(application_number);
CREATE INDEX idx_verif_type_status ON verification_requests(verification_type, status);

CREATE TABLE IF NOT EXISTS verification_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    discrepancy_score DECIMAL(5,2) DEFAULT 0.00 NOT NULL,
    verification_outcome VARCHAR(50) NOT NULL,
    raw_external_response JSON NOT NULL,
    caseworker_notes TEXT,
    overridden_by VARCHAR(100),
    overridden_at TIMESTAMP NULL,
    CONSTRAINT fk_verif_result_req FOREIGN KEY (request_id) REFERENCES verification_requests(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS outbox_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(36) UNIQUE NOT NULL,
    topic VARCHAR(150) NOT NULL,
    aggregate_id VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload JSON NOT NULL,
    published BOOLEAN DEFAULT FALSE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_verif_outbox_pub ON outbox_events(published, created_at);
