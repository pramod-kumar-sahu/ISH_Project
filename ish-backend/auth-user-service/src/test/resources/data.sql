INSERT INTO roles (name, description) VALUES
('ROLE_SYS_ADMIN', 'Platform System Administrator with global operational privileges'),
('ROLE_POLICY_ADMIN', 'Policy & Rules Administrator managing FPL tables and notice templates'),
('ROLE_CASEWORKER', 'Eligibility Caseworker processing applications, verifications and cases'),
('ROLE_SUPERVISOR', 'Case Supervisor approving high-dollar determinations and reviewing caseloads'),
('ROLE_APPEALS_OFFICER', 'Administrative Fair Hearing Officer conducting appeal hearings'),
('ROLE_QA_AUDITOR', 'Quality Assurance Auditor inspecting cases for payment accuracy compliance'),
('ROLE_FINANCE_OFFICER', 'Financial Controller overseeing batch disbursements and reconciliation'),
('ROLE_CITIZEN', 'Registered Applicant / Beneficiary accessing self-service citizen portal'),
('ROLE_AUTH_REP', 'Authorized Legal Representative managing benefits on behalf of a citizen');

INSERT INTO permissions (permission_name) VALUES
('APP_READ'), ('APP_CREATE'), ('APP_UPDATE'), ('APP_SUBMIT'),
('ELIG_EVALUATE'), ('ELIG_OVERRIDE'),
('BENEFIT_VIEW'), ('BENEFIT_AUTHORIZE'), ('BENEFIT_DISBURSE'),
('TASK_WORK'), ('TASK_ASSIGN'),
('AUDIT_READ'), ('USER_ADMIN'), ('RULES_CONFIG'),
('USER_READ'), ('ROLE_READ'), ('ROLE_ASSIGN'),
('CONFIG_READ'), ('CONFIG_WRITE'),
('CASE_READ'), ('CASE_WRITE'),
('DOC_UPLOAD'), ('DOC_READ'), ('REPORT_VIEW');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'ROLE_SYS_ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'APP_CREATE', 'APP_UPDATE', 'APP_SUBMIT',
    'ELIG_EVALUATE', 'CASE_READ', 'CASE_WRITE',
    'TASK_WORK', 'DOC_UPLOAD', 'DOC_READ', 'BENEFIT_VIEW', 'REPORT_VIEW'
) WHERE r.name = 'ROLE_CASEWORKER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'ELIG_EVALUATE', 'ELIG_OVERRIDE',
    'BENEFIT_VIEW', 'BENEFIT_AUTHORIZE',
    'CASE_READ', 'CASE_WRITE', 'TASK_WORK', 'TASK_ASSIGN',
    'USER_READ', 'ROLE_READ', 'AUDIT_READ', 'DOC_READ', 'REPORT_VIEW'
) WHERE r.name = 'ROLE_SUPERVISOR';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.permission_name IN (
    'APP_READ', 'APP_CREATE', 'APP_UPDATE', 'APP_SUBMIT',
    'CASE_READ', 'DOC_UPLOAD', 'DOC_READ', 'BENEFIT_VIEW'
) WHERE r.name = 'ROLE_CITIZEN';
