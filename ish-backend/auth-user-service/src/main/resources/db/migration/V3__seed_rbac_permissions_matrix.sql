-- ============================================================================
-- V3__seed_rbac_permissions_matrix.sql
-- Completes RBAC permission catalog and role-to-permission mappings across all 9 roles
-- ============================================================================

INSERT IGNORE INTO permissions (permission_name) VALUES
('USER_READ'),
('ROLE_READ'),
('ROLE_ASSIGN'),
('CONFIG_READ'),
('CONFIG_WRITE'),
('CASE_READ'),
('CASE_WRITE'),
('DOC_UPLOAD'),
('DOC_READ'),
('REPORT_VIEW');

-- ROLE_SYS_ADMIN: ensure all permissions including newly added Sprint 1 ones
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'ROLE_SYS_ADMIN';

-- ROLE_POLICY_ADMIN
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'RULES_CONFIG', 'CONFIG_READ', 'CONFIG_WRITE', 'ELIG_EVALUATE', 'REPORT_VIEW'
) WHERE r.name = 'ROLE_POLICY_ADMIN';

-- ROLE_CASEWORKER
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'APP_CREATE', 'APP_UPDATE', 'APP_SUBMIT',
    'ELIG_EVALUATE', 'CASE_READ', 'CASE_WRITE',
    'TASK_WORK', 'DOC_UPLOAD', 'DOC_READ', 'BENEFIT_VIEW', 'REPORT_VIEW'
) WHERE r.name = 'ROLE_CASEWORKER';

-- ROLE_SUPERVISOR
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'ELIG_EVALUATE', 'ELIG_OVERRIDE',
    'BENEFIT_VIEW', 'BENEFIT_AUTHORIZE',
    'CASE_READ', 'CASE_WRITE', 'TASK_WORK', 'TASK_ASSIGN',
    'USER_READ', 'ROLE_READ', 'AUDIT_READ', 'DOC_READ', 'REPORT_VIEW'
) WHERE r.name = 'ROLE_SUPERVISOR';

-- ROLE_APPEALS_OFFICER
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'CASE_READ', 'DOC_READ', 'AUDIT_READ', 'REPORT_VIEW'
) WHERE r.name = 'ROLE_APPEALS_OFFICER';

-- ROLE_QA_AUDITOR
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'CASE_READ', 'DOC_READ', 'BENEFIT_VIEW', 'AUDIT_READ', 'REPORT_VIEW'
) WHERE r.name = 'ROLE_QA_AUDITOR';

-- ROLE_FINANCE_OFFICER
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'BENEFIT_VIEW', 'BENEFIT_AUTHORIZE', 'BENEFIT_DISBURSE', 'AUDIT_READ', 'REPORT_VIEW'
) WHERE r.name = 'ROLE_FINANCE_OFFICER';

-- ROLE_CITIZEN
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'APP_CREATE', 'APP_UPDATE', 'APP_SUBMIT',
    'CASE_READ', 'DOC_UPLOAD', 'DOC_READ', 'BENEFIT_VIEW'
) WHERE r.name = 'ROLE_CITIZEN';

-- ROLE_AUTH_REP
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'APP_CREATE', 'APP_UPDATE', 'APP_SUBMIT',
    'CASE_READ', 'DOC_UPLOAD', 'DOC_READ', 'BENEFIT_VIEW'
) WHERE r.name = 'ROLE_AUTH_REP';
