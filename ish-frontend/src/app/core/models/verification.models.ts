export type VerificationType = 'IDENTITY_SSA' | 'WAGE_CLEARINGHOUSE' | 'ASSET_REGISTRY';
export type VerificationOutcome =
  | 'VERIFIED'
  | 'DISCREPANCY_FLAGGED'
  | 'FAILED'
  | 'PENDING_MANUAL_REVIEW'
  | 'OVERRIDDEN';

export interface VerificationCheckResponse {
  requestUuid: string;
  applicationNumber: string;
  memberUuid: string;
  applicantName: string;
  ssnMasked: string;
  verificationType: VerificationType;
  status: string;
  outcome: VerificationOutcome;
  discrepancyScore: number;
  rawExternalResponse: string;
  caseworkerNotes?: string | null;
  overriddenBy?: string | null;
  overriddenAt?: string | null;
  requestTimestamp: string;
  responseTimestamp?: string | null;
}

export interface VerificationReportResponse {
  applicationNumber: string;
  overallStatus: string;
  maxDiscrepancyScore: number;
  manualReviewRequired: boolean;
  checks: VerificationCheckResponse[];
}

export interface TriggerVerificationRequest {
  applicationNumber: string;
  memberUuid: string;
  applicantName: string;
  ssn: string;
  declaredMonthlyIncome: number;
  declaredCountableAssets: number;
  employerName?: string;
  simulateExternalFault?: boolean;
}
