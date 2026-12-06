export interface BenefitAppeal {
  appealUuid: string;
  caseNumber: string;
  citizenUsername: string;
  disputedDecision: string;
  appealReason: string;
  hearingOfficer?: string;
  appealStatus: string;
  rulingNotes?: string;
  decidedAt?: string;
  createdAt: string;
}

export interface QaAudit {
  auditUuid: string;
  caseNumber: string;
  auditorUsername: string;
  accuracyScore: number;
  defectCategory?: string;
  findings: string;
  remediationRequired: boolean;
  auditStatus: string;
  createdAt: string;
}

export interface ComplianceHold {
  holdUuid: string;
  caseNumber: string;
  holdType: string;
  reason: string;
  activeHold: boolean;
  placedBy: string;
  releasedBy?: string;
  createdAt: string;
}

export interface SupportTicket {
  ticketUuid: string;
  citizenUsername: string;
  caseNumber?: string;
  category: string;
  subject: string;
  description: string;
  priority: string;
  ticketStatus: string;
  assignedAgent?: string;
  resolutionNotes?: string;
  createdAt: string;
}
