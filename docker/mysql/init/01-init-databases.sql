-- ============================================================================
-- ISH Enterprise Benefits Management System
-- Initial Multi-Database Provisioning Script for Local & Containerized Setup
-- ============================================================================

-- 1. Authentication, RBAC & Security Audit
CREATE DATABASE IF NOT EXISTS ish_auth_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 2. Application Intake & Citizen Portal
CREATE DATABASE IF NOT EXISTS ish_application_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 3. Verification & External Integration Hub
CREATE DATABASE IF NOT EXISTS ish_verification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 4. Eligibility Determination & Rules Engine
CREATE DATABASE IF NOT EXISTS ish_eligibility_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 5. Master Case Management, Tasks & Appeals
CREATE DATABASE IF NOT EXISTS ish_case_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 6. Benefit Issuance, EBT Ledger & Payments
CREATE DATABASE IF NOT EXISTS ish_payment_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 7. Document Management & Notices Correspondence
CREATE DATABASE IF NOT EXISTS ish_document_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 8. Reporting, Analytics & Data Archival
CREATE DATABASE IF NOT EXISTS ish_analytics_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
