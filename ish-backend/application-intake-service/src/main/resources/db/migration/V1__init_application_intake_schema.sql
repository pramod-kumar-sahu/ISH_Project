-- ============================================================================
-- V1__init_application_intake_schema.sql
-- Initial Schema Migration for application-intake-service (ish_application_db)
-- ============================================================================

CREATE TABLE IF NOT EXISTS applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_number VARCHAR(30) UNIQUE NOT NULL,
    citizen_user_uuid VARCHAR(36) NOT NULL,
    primary_applicant_name VARCHAR(200) NOT NULL,
    primary_applicant_ssn_encrypted VARCHAR(255) NOT NULL,
    primary_applicant_ssn_masked VARCHAR(11) NOT NULL,
    primary_applicant_ssn_search_hash VARCHAR(64) NOT NULL,
    date_of_birth DATE NOT NULL,
    residential_address_line1 VARCHAR(255) NOT NULL,
    residential_address_line2 VARCHAR(255),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(2) NOT NULL,
    zip_code VARCHAR(10) NOT NULL,
    county VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL,
    programs_requested JSON NOT NULL,
    status VARCHAR(30) NOT NULL,
    is_expedited BOOLEAN DEFAULT FALSE NOT NULL,
    submission_timestamp TIMESTAMP NULL,
    statutory_deadline_date DATE NULL,
    duplicate_check_status VARCHAR(30) DEFAULT 'NOT_CHECKED' NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_app_ssn_hash ON applications(primary_applicant_ssn_search_hash);
CREATE INDEX idx_app_citizen_uuid ON applications(citizen_user_uuid);
CREATE INDEX idx_app_status ON applications(status);

CREATE TABLE IF NOT EXISTS household_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    member_uuid VARCHAR(36) UNIQUE NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    relationship_to_head VARCHAR(50) NOT NULL,
    date_of_birth DATE NOT NULL,
    gender VARCHAR(20) NOT NULL,
    ssn_encrypted VARCHAR(255) NOT NULL,
    ssn_masked VARCHAR(11) NOT NULL,
    ssn_search_hash VARCHAR(64) NOT NULL,
    is_us_citizen BOOLEAN DEFAULT TRUE NOT NULL,
    is_pregnant BOOLEAN DEFAULT FALSE NOT NULL,
    is_disabled BOOLEAN DEFAULT FALSE NOT NULL,
    is_applying_for_benefits BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL,
    CONSTRAINT fk_hm_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_member_ssn_hash ON household_members(ssn_search_hash);

CREATE TABLE IF NOT EXISTS declared_incomes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    income_type VARCHAR(50) NOT NULL,
    employer_name VARCHAR(150),
    frequency VARCHAR(30) NOT NULL,
    gross_amount DECIMAL(12,2) NOT NULL,
    standardized_monthly_amount DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_income_member FOREIGN KEY (member_id) REFERENCES household_members(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS declared_assets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    asset_type VARCHAR(50) NOT NULL,
    institution_name VARCHAR(150),
    countable_value DECIMAL(12,2) NOT NULL,
    is_exempt BOOLEAN DEFAULT FALSE NOT NULL,
    CONSTRAINT fk_asset_member FOREIGN KEY (member_id) REFERENCES household_members(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS declared_expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    expense_type VARCHAR(50) NOT NULL,
    monthly_amount DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_expense_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE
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

CREATE INDEX idx_outbox_published ON outbox_events(published, created_at);
