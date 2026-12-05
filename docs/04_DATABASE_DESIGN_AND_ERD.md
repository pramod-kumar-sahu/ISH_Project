# Integrated Social Health (ISH) Benefits Management System
## Document 04: Database Design, Schema Specifications & ER Diagrams

---

### 1. Database Architecture & Design Strategy

The ISH platform adheres strictly to the **Database-per-Service** design pattern. Each microservice manages its own schema within MySQL 8.0.

```mermaid
graph TD
    subgraph Databases ["Dedicated Schemas per Microservice (MySQL 8.0)"]
        DB1[("ish_auth_db\n(Port 3306)")]
        DB2[("ish_application_db\n(Port 3306)")]
        DB3[("ish_verification_db\n(Port 3306)")]
        DB4[("ish_eligibility_db\n(Port 3306)")]
        DB5[("ish_case_db\n(Port 3306)")]
        DB6[("ish_payment_db\n(Port 3306)")]
        DB7[("ish_document_db\n(Port 3306)")]
        DB8[("ish_analytics_db\n(Port 3306)")]
    end
    
    Cache[("Redis 7.x In-Memory\n(Port 6379)\n[Tokens, FPL Rules, Aggregated KPIs]")]
```

#### Core Data Modeling Guidelines:
1. **No Distributed Foreign Keys:** Services reference entities in other services purely via immutable surrogate keys (e.g., `application_id`, `case_id`, `citizen_id`).
2. **Standard Audit Columns:** Every single entity table contains:
   - `created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL`
   - `created_by VARCHAR(100) NOT NULL`
   - `updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL`
   - `updated_by VARCHAR(100) NOT NULL`
   - `version BIGINT DEFAULT 0 NOT NULL` (for Optimistic Locking)
3. **Optimistic Locking:** All state-sensitive tables (`cases`, `applications`, `ebt_accounts`) leverage JPA `@Version` to prevent concurrent modification anomalies.
4. **Synthetic Data Integrity:** Synthetic SSNs are stored as 9-character alphanumeric strings with an internal format flag (`IS_SYNTHETIC = TRUE`).

---

### 2. Relational vs. NoSQL Evaluation (MongoDB Justification Analysis)

A foundational architectural requirement is evaluating whether **MongoDB** is justified alongside MySQL:

| Criteria | MySQL 8.0 Relational | MongoDB NoSQL Document Store | Architectural Decision for ISH |
| :--- | :--- | :--- | :--- |
| **Transactional Integrity (ACID)** | High (Strict ACID with row-level locking, foreign keys, and rollbacks). | Moderate (Multi-document ACID supported but adds latency and complexity). | **MySQL is preferred for all core ledger and eligibility domains** where improper payment or inconsistent ledger states violate government audit standards. |
| **Dynamic / Nested Data Schemas** | Native `JSON` column type introduced in MySQL 8.0 allows indexing and querying flexible nested objects. | Native BSON documents; ideal for unpredictable schemas. | **MySQL 8.0 JSON columns** satisfy our need to store raw third-party clearinghouse responses and dynamic questionnaire answers without running a second database cluster. |
| **Reporting & Aggregation** | Robust SQL analytic functions, window functions, and joins. | Aggregation pipeline. | SQL is standard for complex public assistance cross-tabulations. |
| **Operational Simplicity** | Single database engine to deploy, back up, monitor, and tune. | Requires maintaining two distinct cluster topologies, connection pools, and backup tools. | Maintaining purely MySQL + Redis minimizes infrastructure overhead while satisfying 100% of functional requirements. |

> [!NOTE]
> **Architectural Verdict on MongoDB:**  
> In public sector benefits systems, strict ACID compliance, schema enforcement, relational integrity (household $\to$ incomes $\to$ deductions), and transactional ledgers (EBT disbursements, recovery claims) make **MySQL 8.0 the optimal primary database**. The flexible requirements (such as storing raw third-party verification XML/JSON payloads and dynamic application questionnaires) are solved natively using **MySQL 8.0 `JSON` columns and Virtual Generated Columns**. Therefore, introducing MongoDB is rejected to avoid unnecessary operational complexity and distributed cross-engine transactions.

---

### 3. Detailed Microservice Schemas & Data Dictionaries

---

#### Service 1: `ish_auth_db` (Authentication & Security)

```sql
-- Users table
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_uuid VARCHAR(36) UNIQUE NOT NULL,
    username VARCHAR(100) UNIQUE NOT NULL,
    email VARCHAR(150) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20),
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    is_mfa_enabled BOOLEAN DEFAULT FALSE NOT NULL,
    failed_login_attempts INT DEFAULT 0 NOT NULL,
    account_locked_until TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL
);

-- Roles table
CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) UNIQUE NOT NULL, -- e.g. ROLE_CITIZEN, ROLE_CASEWORKER, ROLE_SUPERVISOR
    description VARCHAR(255) NOT NULL
);

-- Permissions table
CREATE TABLE permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    permission_name VARCHAR(100) UNIQUE NOT NULL -- e.g. APP_READ, ELIG_EXECUTE, BENEFIT_AUTHORIZE
);

-- User Roles Mapping
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);

-- Role Permissions Mapping
CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

-- Immutable Security Audit Trail
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    correlation_id VARCHAR(64) NOT NULL,
    actor_id VARCHAR(100) NOT NULL,
    actor_role VARCHAR(50) NOT NULL,
    actor_ip VARCHAR(45) NOT NULL,
    action_type VARCHAR(100) NOT NULL,
    resource_type VARCHAR(100) NOT NULL,
    resource_id VARCHAR(100) NOT NULL,
    previous_state JSON,
    new_state JSON,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
CREATE INDEX idx_audit_corr_id ON audit_logs(correlation_id);
CREATE INDEX idx_audit_actor ON audit_logs(actor_id);
```

---

#### Service 2: `ish_application_db` (Application Intake & Citizen Portal)

```sql
-- Applications table
CREATE TABLE applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_number VARCHAR(30) UNIQUE NOT NULL, -- e.g. APP-2026-98124
    citizen_user_uuid VARCHAR(36) NOT NULL,
    primary_applicant_name VARCHAR(200) NOT NULL,
    primary_applicant_ssn_encrypted VARCHAR(255) NOT NULL,
    primary_applicant_ssn_masked VARCHAR(11) NOT NULL, -- ***-**-1234
    primary_applicant_ssn_search_hash VARCHAR(64) NOT NULL, -- Salted SHA-256 for O(1) exact match
    date_of_birth DATE NOT NULL,
    residential_address_line1 VARCHAR(255) NOT NULL,
    residential_address_line2 VARCHAR(255),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(2) NOT NULL,
    zip_code VARCHAR(10) NOT NULL,
    county VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL,
    programs_requested JSON NOT NULL, -- ["MEDICAID", "SNAP", "TANF"]
    status VARCHAR(30) NOT NULL, -- DRAFT, SUBMITTED, UNDER_REVIEW, APPROVED, DENIED
    is_expedited BOOLEAN DEFAULT FALSE NOT NULL,
    submission_timestamp TIMESTAMP NULL,
    statutory_deadline_date DATE NULL,
    duplicate_check_status VARCHAR(30) DEFAULT 'NOT_CHECKED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL
);
CREATE INDEX idx_app_ssn_hash ON applications(primary_applicant_ssn_search_hash);

-- Household Members table
CREATE TABLE household_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    member_uuid VARCHAR(36) UNIQUE NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    relationship_to_head VARCHAR(50) NOT NULL, -- SELF, SPOUSE, CHILD, PARENT, OTHER
    date_of_birth DATE NOT NULL,
    gender VARCHAR(20) NOT NULL,
    ssn_encrypted VARCHAR(255) NOT NULL,
    ssn_masked VARCHAR(11) NOT NULL,
    ssn_search_hash VARCHAR(64) NOT NULL, -- Salted SHA-256
    is_us_citizen BOOLEAN DEFAULT TRUE NOT NULL,
    is_pregnant BOOLEAN DEFAULT FALSE NOT NULL,
    is_disabled BOOLEAN DEFAULT FALSE NOT NULL,
    is_applying_for_benefits BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL,
    FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE
);
CREATE INDEX idx_member_ssn_hash ON household_members(ssn_search_hash);

-- Member Income Declarations
CREATE TABLE declared_incomes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    income_type VARCHAR(50) NOT NULL, -- WAGES, SELF_EMPLOYMENT, CHILD_SUPPORT, SSI, UNEMPLOYMENT
    employer_name VARCHAR(150),
    frequency VARCHAR(30) NOT NULL, -- WEEKLY, BI_WEEKLY, MONTHLY, ANNUAL
    gross_amount DECIMAL(12,2) NOT NULL,
    standardized_monthly_amount DECIMAL(12,2) NOT NULL,
    FOREIGN KEY (member_id) REFERENCES household_members(id) ON DELETE CASCADE
);

-- Member Asset Declarations
CREATE TABLE declared_assets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    asset_type VARCHAR(50) NOT NULL, -- CHECKING, SAVINGS, STOCKS, VEHICLE, REAL_ESTATE
    institution_name VARCHAR(150),
    countable_value DECIMAL(12,2) NOT NULL,
    is_exempt BOOLEAN DEFAULT FALSE NOT NULL,
    FOREIGN KEY (member_id) REFERENCES household_members(id) ON DELETE CASCADE
);

-- Household Shelter and Utility Expenses
CREATE TABLE declared_expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    expense_type VARCHAR(50) NOT NULL, -- RENT, MORTGAGE, PROPERTY_TAX, UTILITY_HEATING, CHILD_CARE
    monthly_amount DECIMAL(12,2) NOT NULL,
    FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE
);

-- Change Reports
CREATE TABLE change_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_number VARCHAR(30) NOT NULL,
    reporting_citizen_uuid VARCHAR(36) NOT NULL,
    change_category VARCHAR(50) NOT NULL, -- INCOME, ADDRESS, HOUSEHOLD_MEMBER
    change_details JSON NOT NULL,
    effective_date DATE NOT NULL,
    status VARCHAR(30) DEFAULT 'PENDING_REVIEW' NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
```

---

#### Service 3: `ish_verification_db` (Verification & External Integration)

```sql
CREATE TABLE verification_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    verification_type VARCHAR(50) NOT NULL, -- IDENTITY_SSA, WAGE_CLEARINGHOUSE, ASSET_REGISTRY
    request_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    response_timestamp TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL, -- PENDING, COMPLETED, TIMED_OUT, FAILED
    retry_count INT DEFAULT 0 NOT NULL
);

CREATE TABLE verification_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    discrepancy_score DECIMAL(5,2) DEFAULT 0.00 NOT NULL,
    verification_outcome VARCHAR(50) NOT NULL, -- VERIFIED, DISCREPANCY_FLAGGED, FAILED
    raw_external_response JSON NOT NULL,
    caseworker_notes TEXT,
    FOREIGN KEY (request_id) REFERENCES verification_requests(id)
);
```

---

#### Service 4: `ish_eligibility_db` (Eligibility Determination & Rules Engine)

```sql
-- Versioned Federal Poverty Level (FPL) Guidelines
CREATE TABLE fpl_guidelines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    program_year INT NOT NULL,
    household_size INT NOT NULL,
    annual_fpl_amount DECIMAL(12,2) NOT NULL,
    monthly_fpl_amount DECIMAL(12,2) NOT NULL,
    effective_start_date DATE NOT NULL,
    effective_end_date DATE NOT NULL,
    UNIQUE KEY uk_fpl_year_size (program_year, household_size)
);

-- Program Rule Configurations
CREATE TABLE rule_configurations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    program_code VARCHAR(20) NOT NULL, -- MEDICAID, SNAP, TANF
    rule_key VARCHAR(100) NOT NULL, -- e.g. SNAP_GROSS_INCOME_FPL_PCT, SNAP_ASSET_LIMIT_STD
    parameter_value VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NOT NULL
);

-- Historical Eligibility Determinations
CREATE TABLE eligibility_determinations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    determination_uuid VARCHAR(36) UNIQUE NOT NULL,
    application_id BIGINT NOT NULL,
    case_number VARCHAR(30) NULL,
    program_code VARCHAR(20) NOT NULL,
    determination_status VARCHAR(30) NOT NULL, -- APPROVED, DENIED
    denial_reason_code VARCHAR(50), -- OVER_INCOME, EXCESS_ASSETS, CITIZENSHIP_FAILED
    gross_monthly_income DECIMAL(12,2) NOT NULL,
    net_monthly_income DECIMAL(12,2) NOT NULL,
    calculated_monthly_allotment DECIMAL(12,2) DEFAULT 0.00 NOT NULL,
    certification_start_date DATE,
    certification_end_date DATE,
    rule_execution_log JSON NOT NULL, -- Step-by-step evaluation trace
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
```

---

#### Service 5: `ish_case_db` (Case Management & Workflows)

```sql
-- Master Cases
CREATE TABLE cases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_number VARCHAR(30) UNIQUE NOT NULL, -- CAS-2026-44012
    primary_citizen_uuid VARCHAR(36) NOT NULL,
    case_status VARCHAR(30) NOT NULL, -- ACTIVE, SUSPENDED, PENDING_RECERTIFICATION, CLOSED
    assigned_caseworker_id VARCHAR(100),
    assigned_supervisor_id VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL
);

-- Program Enrollments per Case
CREATE TABLE case_programs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id BIGINT NOT NULL,
    program_code VARCHAR(20) NOT NULL, -- MEDICAID, SNAP, TANF
    program_status VARCHAR(30) NOT NULL, -- ACTIVE, SUSPENDED, TERMINATED
    current_allotment DECIMAL(12,2) DEFAULT 0.00 NOT NULL,
    recertification_due_date DATE NOT NULL,
    FOREIGN KEY (case_id) REFERENCES cases(id) ON DELETE CASCADE
);

-- Workload Tasks (Supports both Application triage and Ongoing Case tasks)
CREATE TABLE tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_type VARCHAR(30) NOT NULL, -- APPLICATION, CASE, APPEAL
    entity_reference_id VARCHAR(50) NOT NULL, -- e.g. APP-2026-98124 or CAS-2026-44012
    case_id BIGINT NULL,
    task_type VARCHAR(50) NOT NULL, -- VERIFY_DOCS, CONDUCT_INTERVIEW, SUPERVISOR_OVERRIDE_REVIEW, EXPEDITED_TRIAGE
    priority VARCHAR(20) DEFAULT 'MEDIUM' NOT NULL, -- LOW, MEDIUM, HIGH, URGENT
    assigned_to_user_id VARCHAR(100),
    due_date DATE NOT NULL,
    status VARCHAR(30) DEFAULT 'OPEN' NOT NULL, -- OPEN, IN_PROGRESS, RESOLVED, CANCELLED
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (case_id) REFERENCES cases(id) ON DELETE SET NULL
);
CREATE INDEX idx_task_entity ON tasks(entity_type, entity_reference_id);
CREATE INDEX idx_task_assigned ON tasks(assigned_to_user_id, status);

-- Citizen Appointments
CREATE TABLE appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id BIGINT NOT NULL,
    appointment_type VARCHAR(50) NOT NULL, -- PHONE_INTERVIEW, IN_PERSON
    scheduled_start TIMESTAMP NOT NULL,
    scheduled_end TIMESTAMP NOT NULL,
    caseworker_id VARCHAR(100) NOT NULL,
    status VARCHAR(30) DEFAULT 'SCHEDULED' NOT NULL, -- SCHEDULED, COMPLETED, NO_SHOW, RESCHEDULED
    FOREIGN KEY (case_id) REFERENCES cases(id)
);

-- Appeals & Grievances
CREATE TABLE appeals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id BIGINT NOT NULL,
    appellant_citizen_uuid VARCHAR(36) NOT NULL,
    disputed_program VARCHAR(20) NOT NULL,
    filing_date DATE NOT NULL,
    hearing_date TIMESTAMP NULL,
    hearing_officer_id VARCHAR(100),
    aid_paid_pending BOOLEAN DEFAULT FALSE NOT NULL,
    appeal_status VARCHAR(30) DEFAULT 'PENDING_HEARING' NOT NULL, -- PENDING_HEARING, UPHELD, OVERTURNED, WITHDRAWN
    final_verdict_notes TEXT,
    FOREIGN KEY (case_id) REFERENCES cases(id)
);

-- Supervisor Approval Workflows
CREATE TABLE supervisor_approvals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id BIGINT NOT NULL,
    requested_by_caseworker_id VARCHAR(100) NOT NULL,
    action_type VARCHAR(50) NOT NULL, -- HIGH_DOLLAR_ALLOTMENT, MANUAL_RULE_OVERRIDE
    dollar_amount DECIMAL(12,2),
    caseworker_justification TEXT NOT NULL,
    supervisor_status VARCHAR(30) DEFAULT 'PENDING' NOT NULL, -- PENDING, APPROVED, REJECTED
    reviewed_by_supervisor_id VARCHAR(100),
    review_timestamp TIMESTAMP NULL,
    supervisor_comments TEXT,
    FOREIGN KEY (case_id) REFERENCES cases(id)
);
```

---

#### Service 6: `ish_payment_db` (Benefit Issuance & Payment Ledger)

```sql
-- Authorized Monthly Issuances
CREATE TABLE benefit_issuances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    issuance_reference VARCHAR(36) UNIQUE NOT NULL,
    case_number VARCHAR(30) NOT NULL,
    program_code VARCHAR(20) NOT NULL,
    benefit_month_year VARCHAR(7) NOT NULL, -- '2026-11'
    authorized_amount DECIMAL(12,2) NOT NULL,
    disbursement_method VARCHAR(20) NOT NULL, -- EBT_CARD, DIRECT_DEPOSIT_ACH, WARRANT_CHECK
    issuance_status VARCHAR(30) NOT NULL, -- AUTHORIZED, SENT_TO_CLEARING, DISBURSED, FAILED
    disbursement_timestamp TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE KEY uk_issuance_case_prog_month (case_number, program_code, benefit_month_year)
);

-- Synthetic EBT Accounts
CREATE TABLE ebt_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(30) UNIQUE NOT NULL,
    case_number VARCHAR(30) UNIQUE NOT NULL,
    citizen_uuid VARCHAR(36) NOT NULL,
    current_snap_balance DECIMAL(12,2) DEFAULT 0.00 NOT NULL,
    current_cash_balance DECIMAL(12,2) DEFAULT 0.00 NOT NULL,
    card_status VARCHAR(20) DEFAULT 'ACTIVE' NOT NULL, -- ACTIVE, LOCKED, SUSPENDED
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL
);

-- EBT Transactions Ledger
CREATE TABLE ebt_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_uuid VARCHAR(36) UNIQUE NOT NULL,
    account_id BIGINT NOT NULL,
    transaction_type VARCHAR(20) NOT NULL, -- CREDIT_MONTHLY_BENEFIT, DEBIT_PURCHASE, ADJUSTMENT_OFFSET
    program_type VARCHAR(20) NOT NULL, -- SNAP, CASH
    amount DECIMAL(12,2) NOT NULL,
    balance_after DECIMAL(12,2) NOT NULL,
    pos_terminal_reference VARCHAR(100),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (account_id) REFERENCES ebt_accounts(id)
);

-- Benefit Recovery Claims (Overpayments)
CREATE TABLE benefit_recovery_claims (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    claim_number VARCHAR(30) UNIQUE NOT NULL,
    case_number VARCHAR(30) NOT NULL,
    program_code VARCHAR(20) NOT NULL,
    cause_category VARCHAR(50) NOT NULL, -- CLIENT_ERROR, AGENCY_ERROR, INTENTIONAL_FRAUD
    total_overpayment_amount DECIMAL(12,2) NOT NULL,
    recovered_amount DECIMAL(12,2) DEFAULT 0.00 NOT NULL,
    balance_remaining DECIMAL(12,2) NOT NULL,
    monthly_recoupment_percentage DECIMAL(5,2) DEFAULT 10.00 NOT NULL,
    claim_status VARCHAR(30) DEFAULT 'ACTIVE' NOT NULL -- ACTIVE, PAID_IN_FULL, COMPROMISED
);
```

---

#### Service 7: `ish_document_db` (Document & Correspondence)

```sql
CREATE TABLE documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_uuid VARCHAR(36) UNIQUE NOT NULL,
    entity_reference_type VARCHAR(30) NOT NULL, -- APPLICATION, CASE, APPEAL
    entity_reference_id VARCHAR(36) NOT NULL,
    document_category VARCHAR(50) NOT NULL, -- PAYSTUB, TAX_RETURN, ID_PROOF, MEDICAL_RECORD
    original_filename VARCHAR(255) NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    verification_status VARCHAR(30) DEFAULT 'PENDING_REVIEW' NOT NULL,
    virus_scan_passed BOOLEAN DEFAULT TRUE NOT NULL,
    uploaded_by VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE notices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    notice_uuid VARCHAR(36) UNIQUE NOT NULL,
    case_number VARCHAR(30) NOT NULL,
    notice_type VARCHAR(50) NOT NULL, -- APPROVAL, DENIAL, REDUCTION, TERMINATION, RECERTIFICATION
    recipient_email VARCHAR(150) NOT NULL,
    recipient_address TEXT NOT NULL,
    template_id VARCHAR(50) NOT NULL,
    rendered_pdf_path VARCHAR(500) NOT NULL,
    dispatch_status VARCHAR(30) DEFAULT 'GENERATED' NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
```

---

### 4. Core Domain Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    APPLICATIONS ||--o{ HOUSEHOLD_MEMBERS : contains
    HOUSEHOLD_MEMBERS ||--o{ DECLARED_INCOMES : earns
    HOUSEHOLD_MEMBERS ||--o{ DECLARED_ASSETS : owns
    APPLICATIONS ||--o{ DECLARED_EXPENSES : incurs
    APPLICATIONS ||--|| ELIGIBILITY_DETERMINATIONS : generates
    
    CASES ||--o{ CASE_PROGRAMS : enrolls
    CASES ||--o{ TASKS : generates
    CASES ||--o{ APPOINTMENTS : schedules
    CASES ||--o{ APPEALS : disputes
    CASES ||--o{ SUPERVISOR_APPROVALS : gates
    CASES ||--o{ BENEFIT_ISSUANCES : disburses
    
    BENEFIT_ISSUANCES ||--|| EBT_TRANSACTIONS : posts
    EBT_ACCOUNTS ||--o{ EBT_TRANSACTIONS : records
    CASES ||--o{ BENEFIT_RECOVERY_CLAIMS : owes
```

---

### 5. Automated Schema Migrations (Flyway Strategy)

To guarantee consistent schema versioning across development, testcontainers, CI/CD, and production:
- Hibernate `ddl-auto` is strictly set to `validate` (never `update` or `create-drop` in enterprise services).
- Every microservice includes `flyway-core` and `flyway-mysql` dependencies.
- SQL scripts are placed under `src/main/resources/db/migration/`:
  - `V1__init_schema.sql`: Base tables, foreign keys, indexes, and constraints.
  - `V2__seed_reference_data.sql`: Standard reference codes, initial roles, and admin permissions.
- Flyway automatically checks the `flyway_schema_history` table on Spring Boot startup and applies migrations in an atomic transaction before JPA EntityManager initialization.
