export type ProgramType = 'MEDICAID' | 'SNAP' | 'TANF';
export type CaseStatus = 'PENDING_CERTIFICATION' | 'PENDING_SUPERVISOR_APPROVAL' | 'ACTIVE' | 'SUSPENDED' | 'CLOSED';
export type TaskStatus = 'OPEN' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';
export type TaskType = 'INITIAL_CERTIFICATION' | 'VERIFICATION_FOLLOWUP' | 'RECERTIFICATION' | 'CHANGE_REVIEW' | 'SUPERVISOR_SIGNOFF';
export type AppointmentType = 'INTAKE_INTERVIEW' | 'RECERTIFICATION_INTERVIEW' | 'DOCUMENT_ASSISTANCE';
export type AppointmentChannel = 'PHONE' | 'VIDEO' | 'IN_PERSON';
export type AppointmentStatus = 'SCHEDULED' | 'COMPLETED' | 'CANCELLED' | 'NO_SHOW';

export interface BenefitCaseResponse {
  caseUuid: string;
  caseNumber: string;
  applicationNumber: string;
  citizenUsername: string;
  primaryApplicantName: string;
  programType: ProgramType;
  caseStatus: CaseStatus;
  monthlyBenefitAmount: number;
  certificationStartDate: string;
  certificationEndDate: string;
  nextRecertificationDate: string;
  assignedCaseworker: string;
  certifiedBy?: string;
  approvedBySupervisor?: string;
  supervisorApprovalRequired: boolean;
  supervisorDecisionNotes?: string;
  createdAt: string;
  updatedAt: string;
}

export interface OpenCaseRequest {
  applicationNumber: string;
  citizenUsername: string;
  primaryApplicantName: string;
  programType: ProgramType;
  monthlyBenefitAmount: number;
  certificationMonths: number;
}

export interface CaseTaskResponse {
  taskUuid: string;
  caseNumber: string;
  taskType: TaskType;
  title: string;
  description?: string;
  priority: TaskPriority;
  taskStatus: TaskStatus;
  assignedTo: string;
  dueDate: string;
  completedBy?: string;
  completedAt?: string;
  createdAt: string;
}

export interface CaseNoteResponse {
  noteUuid: string;
  caseNumber: string;
  authorUsername: string;
  authorRole: string;
  noteType: string;
  content: string;
  createdAt: string;
}

export interface AppointmentResponse {
  appointmentUuid: string;
  caseNumber: string;
  citizenUsername: string;
  caseworkerUsername: string;
  appointmentType: AppointmentType;
  channel: AppointmentChannel;
  scheduledAt: string;
  status: AppointmentStatus;
  meetingNotes?: string;
  createdAt: string;
}

export type ChangeType = 'INCOME_CHANGE' | 'HOUSEHOLD_SIZE_CHANGE' | 'ADDRESS_CHANGE' | 'EMPLOYMENT_LOSS';
export type ChangeReportStatus = 'SUBMITTED' | 'UNDER_REVIEW' | 'APPLIED' | 'REJECTED';

export interface ChangeReportResponse {
  changeUuid: string;
  caseNumber: string;
  citizenUsername: string;
  changeType: ChangeType;
  reportedEffectiveDate: string;
  newMonthlyIncome?: number;
  newHouseholdSize?: number;
  description: string;
  reportStatus: ChangeReportStatus;
  reviewedBy?: string;
  reviewNotes?: string;
  createdAt: string;
}

export interface RecertificationResponse {
  recertUuid: string;
  caseNumber: string;
  citizenUsername: string;
  currentEndDate: string;
  selfAttestedIncome: number;
  householdSize: number;
  proposedMonthlyBenefit?: number;
  status: string;
  processedBy?: string;
  newCertificationStartDate?: string;
  newCertificationEndDate?: string;
  createdAt: string;
}
