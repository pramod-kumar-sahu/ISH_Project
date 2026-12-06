import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import { BenefitAppeal, ComplianceHold, QaAudit, SupportTicket } from '../models/governance.models';

@Injectable({
  providedIn: 'root'
})
export class GovernanceService {
  private readonly http = inject(HttpClient);

  fileAppeal(caseNumber: string, disputedDecision: string, appealReason: string): Observable<BenefitAppeal> {
    return this.http.post<BenefitAppeal>(`${API_CONFIG.baseUrl}/appeals`, {
      caseNumber,
      disputedDecision,
      appealReason
    });
  }

  getMyAppeals(): Observable<BenefitAppeal[]> {
    return this.http.get<BenefitAppeal[]>(`${API_CONFIG.baseUrl}/appeals/my-appeals`);
  }

  listAllAppeals(): Observable<BenefitAppeal[]> {
    return this.http.get<BenefitAppeal[]>(`${API_CONFIG.baseUrl}/appeals`);
  }

  decideAppeal(appealUuid: string, overturnedInFavorOfCitizen: boolean, rulingNotes: string): Observable<BenefitAppeal> {
    return this.http.post<BenefitAppeal>(
      `${API_CONFIG.baseUrl}/appeals/${encodeURIComponent(appealUuid)}/decide`,
      { overturnedInFavorOfCitizen, rulingNotes }
    );
  }

  listQaAudits(): Observable<QaAudit[]> {
    return this.http.get<QaAudit[]>(`${API_CONFIG.baseUrl}/qa/audits`);
  }

  recordQaAudit(caseNumber: string, accuracyScore: number, defectCategory: string, findings: string): Observable<QaAudit> {
    return this.http.post<QaAudit>(`${API_CONFIG.baseUrl}/qa/audits`, {
      caseNumber,
      accuracyScore,
      defectCategory,
      findings
    });
  }

  listComplianceHolds(): Observable<ComplianceHold[]> {
    return this.http.get<ComplianceHold[]>(`${API_CONFIG.baseUrl}/qa/compliance-holds`);
  }

  createSupportTicket(caseNumber: string, category: string, subject: string, description: string): Observable<SupportTicket> {
    return this.http.post<SupportTicket>(`${API_CONFIG.baseUrl}/support/tickets`, {
      caseNumber,
      category,
      subject,
      description
    });
  }

  getMyTickets(): Observable<SupportTicket[]> {
    return this.http.get<SupportTicket[]>(`${API_CONFIG.baseUrl}/support/my-tickets`);
  }

  listAllTickets(): Observable<SupportTicket[]> {
    return this.http.get<SupportTicket[]>(`${API_CONFIG.baseUrl}/support/tickets`);
  }

  resolveTicket(ticketUuid: string, resolutionNotes: string): Observable<SupportTicket> {
    return this.http.patch<SupportTicket>(
      `${API_CONFIG.baseUrl}/support/tickets/${encodeURIComponent(ticketUuid)}/resolve`,
      { resolutionNotes }
    );
  }
}
