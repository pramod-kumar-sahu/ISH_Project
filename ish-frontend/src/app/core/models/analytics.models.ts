export interface ProgramKpiBreakdown {
  programType: string;
  submitted: number;
  approved: number;
  denied: number;
  totalDisbursed: number;
  avgProcessingDays: number;
  slaCompliancePct: number;
}

export interface DailyMetricRow {
  metricDate: string;
  programType: string;
  applicationsSubmitted: number;
  applicationsApproved: number;
  applicationsDenied: number;
  avgProcessingDays: number;
  totalBenefitDisbursed: number;
  expeditedSlaCompliancePct: number;
}

export interface ExecutiveDashboardResponse {
  totalApplicationsSubmitted: number;
  totalApplicationsApproved: number;
  totalApplicationsDenied: number;
  overallApprovalRatePercent: number;
  totalBenefitsDisbursed: number;
  overallAvgProcessingDays: number;
  overallSlaCompliancePercent: number;
  programBreakdown: ProgramKpiBreakdown[];
  timeSeries: DailyMetricRow[];
}
