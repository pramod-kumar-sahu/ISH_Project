export type ApplicationStatus = 'DRAFT' | 'SUBMITTED' | 'UNDER_REVIEW' | 'APPROVED' | 'DENIED';
export type DuplicateCheckStatus = 'NOT_CHECKED' | 'CLEAR' | 'DUPLICATE_FOUND' | 'OVERRIDDEN';
export type IncomeFrequency = 'WEEKLY' | 'BI_WEEKLY' | 'MONTHLY' | 'ANNUAL';

export interface IncomeResponse {
  id: number;
  incomeType: string;
  employerName?: string | null;
  frequency: IncomeFrequency;
  grossAmount: number;
  standardizedMonthlyAmount: number;
}

export interface AssetResponse {
  id: number;
  assetType: string;
  institutionName?: string | null;
  countableValue: number;
  exempt: boolean;
}

export interface ExpenseResponse {
  id: number;
  expenseType: string;
  monthlyAmount: number;
}

export interface HouseholdMemberResponse {
  memberUuid: string;
  firstName: string;
  lastName: string;
  relationshipToHead: string;
  dateOfBirth: string;
  gender: string;
  ssnMasked: string;
  usCitizen: boolean;
  pregnant: boolean;
  disabled: boolean;
  applyingForBenefits: boolean;
  incomes: IncomeResponse[];
  assets: AssetResponse[];
}

export interface ApplicationResponse {
  applicationNumber: string;
  citizenUserUuid: string;
  primaryApplicantName: string;
  primaryApplicantSsnMasked: string;
  dateOfBirth: string;
  residentialAddressLine1: string;
  residentialAddressLine2?: string | null;
  city: string;
  state: string;
  zipCode: string;
  county: string;
  phoneNumber: string;
  email: string;
  programsRequested: string[];
  status: ApplicationStatus;
  expedited: boolean;
  submissionTimestamp?: string | null;
  statutoryDeadlineDate?: string | null;
  duplicateCheckStatus: DuplicateCheckStatus;
  totalStandardizedMonthlyIncome: number;
  totalCountableAssets: number;
  totalMonthlyExpenses: number;
  householdMembers: HouseholdMemberResponse[];
  expenses: ExpenseResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface ApplicationStatusResponse {
  applicationNumber: string;
  status: ApplicationStatus;
  expedited: boolean;
  duplicateCheckStatus: DuplicateCheckStatus;
  programsRequested: string[];
  submissionTimestamp?: string | null;
  statutoryDeadlineDate?: string | null;
  lastUpdatedAt: string;
}

export interface CreateApplicationRequest {
  firstName: string;
  lastName: string;
  ssn: string;
  dateOfBirth: string;
  gender: string;
  residentialAddressLine1: string;
  residentialAddressLine2?: string;
  city: string;
  state: string;
  zipCode: string;
  county: string;
  phoneNumber: string;
  email: string;
  programsRequested: string[];
  usCitizen: boolean;
  pregnant: boolean;
  disabled: boolean;
}

export interface AddHouseholdMemberRequest {
  firstName: string;
  lastName: string;
  relationshipToHead: string;
  dateOfBirth: string;
  gender: string;
  ssn: string;
  usCitizen: boolean;
  pregnant: boolean;
  disabled: boolean;
  applyingForBenefits: boolean;
}

export interface AddIncomeRequest {
  memberUuid: string;
  incomeType: string;
  employerName?: string;
  frequency: IncomeFrequency;
  grossAmount: number;
}

export interface AddAssetRequest {
  memberUuid: string;
  assetType: string;
  institutionName?: string;
  countableValue: number;
  exempt: boolean;
}

export interface AddExpenseRequest {
  expenseType: string;
  monthlyAmount: number;
}

export interface SubmitApplicationRequest {
  attestationAccepted: boolean;
  electronicSignature: string;
  duplicateOverride?: boolean;
}
