export type ProgramType = 'MEDICAID' | 'SNAP' | 'TANF';
export type DeterminationResult = 'ELIGIBLE' | 'INELIGIBLE' | 'PENDING_VERIFICATION';

export interface EvaluateEligibilityRequest {
  applicationNumber: string;
  programs: ProgramType[];
  householdSize: number;
  dependentChildrenCount: number;
  grossEarnedMonthlyIncome: number;
  unearnedMonthlyIncome: number;
  monthlyShelterExpense: number;
  countableAssets: number;
  elderlyOrDisabledPresent: boolean;
  verificationPending: boolean;
  fplYear: number;
}

export interface RuleStepTrace {
  stepCode: string;
  description: string;
  passed: boolean;
  evaluatedValue: string;
  thresholdValue: string;
}

export interface ProgramDeterminationResponse {
  determinationUuid: string;
  applicationNumber: string;
  programType: ProgramType;
  determinationResult: DeterminationResult;
  householdSize: number;
  grossMonthlyIncome: number;
  netMonthlyIncome: number;
  countableAssets: number;
  calculatedMonthlyBenefit: number;
  benefitStartDate?: string;
  benefitEndDate?: string;
  fplPercentageUsed: number;
  ruleVersionApplied: number;
  ruleExecutionLog: RuleStepTrace[];
  denialReasonCodes: string[];
  determinedBy: string;
  createdAt: string;
}

export interface EligibilityEvaluationResponse {
  applicationNumber: string;
  simulation: boolean;
  fplYear: number;
  totalMonthlyBenefit: number;
  supervisorApprovalRequired: boolean;
  determinations: ProgramDeterminationResponse[];
  evaluatedAt: string;
}

export interface FplGuidelineResponse {
  id: number;
  effectiveYear: number;
  householdSize: number;
  annualFplAmount: number;
  monthlyFpl100: number;
  monthlyFpl130: number;
  monthlyFpl138: number;
  monthlyFpl200: number;
  maxSnapAllotment: number;
}

export interface RuleConfigurationResponse {
  id: number;
  ruleKey: string;
  programType: ProgramType;
  versionNumber: number;
  effectiveFrom: string;
  effectiveTo?: string;
  ruleExpression: Record<string, unknown>;
  description: string;
  active: boolean;
  createdByUserId: string;
  updatedAt: string;
}

export interface UpdateRuleConfigurationRequest {
  ruleExpression: Record<string, unknown>;
  description: string;
  effectiveFrom?: string;
}
