-- =============================================================================
-- ISH Eligibility & Rules Engine Service - V2 Seed 2026 FPL & Baseline Rules
-- =============================================================================

INSERT INTO fpl_guidelines (effective_year, household_size, annual_fpl_amount, monthly_fpl_100, monthly_fpl_130, monthly_fpl_138, monthly_fpl_200, max_snap_allotment)
VALUES
    (2026, 1, 15650.00, 1304.17, 1695.42, 1799.75, 2608.33, 292.00),
    (2026, 2, 21150.00, 1762.50, 2291.25, 2432.25, 3525.00, 536.00),
    (2026, 3, 26650.00, 2220.83, 2887.08, 3064.75, 4441.67, 768.00),
    (2026, 4, 32150.00, 2679.17, 3482.92, 3697.25, 5358.33, 975.00),
    (2026, 5, 37650.00, 3137.50, 4078.75, 4329.75, 6275.00, 1158.00),
    (2026, 6, 43150.00, 3595.83, 4674.58, 4962.25, 7191.67, 1390.00),
    (2026, 7, 48650.00, 4054.17, 5270.42, 5594.75, 8108.33, 1536.00),
    (2026, 8, 54150.00, 4512.50, 5866.25, 6227.25, 9025.00, 1756.00);

INSERT INTO rule_configurations (rule_key, program_type, version_number, effective_from, rule_expression_json, description, is_active, created_by_user_id)
VALUES
    ('MEDICAID_MAGI_FPL_THRESHOLD', 'MEDICAID', 1, '2026-01-01',
     '{"fplPercentLimit":138.0,"assetTestExempt":true,"certificationMonths":12}',
     'ACA Adult & Family Medicaid MAGI income threshold at 138% Federal Poverty Level', TRUE, 'SYSTEM_SEED'),
    ('SNAP_GROSS_NET_LIMITS', 'SNAP', 1, '2026-01-01',
     '{"grossFplPercentLimit":130.0,"netFplPercentLimit":100.0,"standardDeduction":198.0,"earnedIncomeDeductionRate":0.20,"assetLimit":2750.0,"elderlyDisabledAssetLimit":4250.0,"certificationMonths":6}',
     'SNAP Federal Food Assistance 130% gross / 100% net FPL test with 20% earned deduction and $2,750/$4,250 asset cap', TRUE, 'SYSTEM_SEED'),
    ('SNAP_MAX_ALLOTMENT_FORMULA', 'SNAP', 1, '2026-01-01',
     '{"benefitReductionRate":0.30,"minimumAllotment":23.0}',
     'Thrifty Food Plan SNAP monthly benefit formula: MaxAllotment - (0.30 * NetIncome)', TRUE, 'SYSTEM_SEED'),
    ('TANF_FAMILY_NEED_STANDARD', 'TANF', 1, '2026-01-01',
     '{"needStandardBase":450.0,"perDependentAddition":175.0,"assetLimit":2000.0,"requiresDependentChild":true,"paymentPercentage":0.65,"certificationMonths":12}',
     'Temporary Assistance for Needy Families cash grant standard requiring at least 1 dependent child', TRUE, 'SYSTEM_SEED');
