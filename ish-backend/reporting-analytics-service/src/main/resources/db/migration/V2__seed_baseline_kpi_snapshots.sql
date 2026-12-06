-- =============================================================================
-- ISH Reporting & Executive Analytics Service - V2 Baseline 2026 KPI Snapshots
-- =============================================================================

INSERT INTO daily_program_metrics
    (metric_date, program_type, applications_submitted, applications_approved, applications_denied, avg_processing_days, total_benefit_disbursed, expedited_sla_compliance_pct)
VALUES
    ('2026-12-01', 'MEDICAID', 140, 112, 28, 6.40, 0.00, 98.50),
    ('2026-12-01', 'SNAP', 210, 178, 32, 4.20, 94600.00, 97.20),
    ('2026-12-01', 'TANF', 65, 42, 23, 8.90, 21450.00, 95.40);
