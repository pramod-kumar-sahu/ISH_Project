import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import { PagedResponse } from '../models/auth.models';
import {
  AppointmentChannel,
  AppointmentResponse,
  AppointmentType,
  BenefitCaseResponse,
  CaseNoteResponse,
  CaseStatus,
  CaseTaskResponse,
  ChangeReportResponse,
  ChangeReportStatus,
  ChangeType,
  OpenCaseRequest,
  RecertificationResponse,
  TaskStatus
} from '../models/case.models';

@Injectable({
  providedIn: 'root'
})
export class CaseService {
  private readonly http = inject(HttpClient);

  openCase(request: OpenCaseRequest): Observable<BenefitCaseResponse> {
    return this.http.post<BenefitCaseResponse>(`${API_CONFIG.baseUrl}/cases`, request);
  }

  supervisorApprove(caseNumber: string, approved: boolean, notes: string): Observable<BenefitCaseResponse> {
    return this.http.post<BenefitCaseResponse>(
      `${API_CONFIG.baseUrl}/cases/${encodeURIComponent(caseNumber)}/supervisor-approve`,
      { approved, notes }
    );
  }

  searchCases(status?: CaseStatus, page = 0, size = 20): Observable<PagedResponse<BenefitCaseResponse>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<PagedResponse<BenefitCaseResponse>>(`${API_CONFIG.baseUrl}/cases`, { params });
  }

  getMyCases(page = 0, size = 20): Observable<PagedResponse<BenefitCaseResponse>> {
    return this.http.get<PagedResponse<BenefitCaseResponse>>(`${API_CONFIG.baseUrl}/cases/my-cases`, {
      params: { page, size }
    });
  }

  getCaseByNumber(caseNumber: string): Observable<BenefitCaseResponse> {
    return this.http.get<BenefitCaseResponse>(`${API_CONFIG.baseUrl}/cases/${encodeURIComponent(caseNumber)}`);
  }

  getNotes(caseNumber: string): Observable<CaseNoteResponse[]> {
    return this.http.get<CaseNoteResponse[]>(`${API_CONFIG.baseUrl}/cases/${encodeURIComponent(caseNumber)}/notes`);
  }

  addNote(caseNumber: string, noteType: string, content: string): Observable<CaseNoteResponse> {
    return this.http.post<CaseNoteResponse>(`${API_CONFIG.baseUrl}/cases/${encodeURIComponent(caseNumber)}/notes`, {
      noteType,
      content
    });
  }

  getMyTaskQueue(): Observable<CaseTaskResponse[]> {
    return this.http.get<CaseTaskResponse[]>(`${API_CONFIG.baseUrl}/tasks/my-queue`);
  }

  updateTaskStatus(taskUuid: string, status: TaskStatus): Observable<CaseTaskResponse> {
    return this.http.patch<CaseTaskResponse>(
      `${API_CONFIG.baseUrl}/tasks/${encodeURIComponent(taskUuid)}/status`,
      { status }
    );
  }

  getAppointments(caseNumber: string): Observable<AppointmentResponse[]> {
    return this.http.get<AppointmentResponse[]>(
      `${API_CONFIG.baseUrl}/appointments/case/${encodeURIComponent(caseNumber)}`
    );
  }

  scheduleAppointment(
    caseNumber: string,
    appointmentType: AppointmentType,
    channel: AppointmentChannel,
    scheduledAt: string,
    meetingNotes: string
  ): Observable<AppointmentResponse> {
    return this.http.post<AppointmentResponse>(`${API_CONFIG.baseUrl}/appointments`, {
      caseNumber,
      appointmentType,
      channel,
      scheduledAt,
      meetingNotes
    });
  }

  reportChange(
    caseNumber: string,
    payload: {
      changeType: ChangeType;
      reportedEffectiveDate: string;
      newMonthlyIncome?: number;
      newHouseholdSize?: number;
      description: string;
    }
  ): Observable<ChangeReportResponse> {
    return this.http.post<ChangeReportResponse>(
      `${API_CONFIG.baseUrl}/cases/${encodeURIComponent(caseNumber)}/changes`,
      payload
    );
  }

  getMyChangeReports(): Observable<ChangeReportResponse[]> {
    return this.http.get<ChangeReportResponse[]>(`${API_CONFIG.baseUrl}/cases/changes/my-reports`);
  }

  getAllChangeReports(): Observable<ChangeReportResponse[]> {
    return this.http.get<ChangeReportResponse[]>(`${API_CONFIG.baseUrl}/cases/changes`);
  }

  reviewChangeReport(
    changeUuid: string,
    status: ChangeReportStatus,
    reviewNotes: string,
    adjustedMonthlyBenefit?: number
  ): Observable<ChangeReportResponse> {
    return this.http.patch<ChangeReportResponse>(
      `${API_CONFIG.baseUrl}/cases/changes/${encodeURIComponent(changeUuid)}/review`,
      { status, reviewNotes, adjustedMonthlyBenefit }
    );
  }

  submitRecertification(
    caseNumber: string,
    selfAttestedIncome: number,
    householdSize: number
  ): Observable<RecertificationResponse> {
    return this.http.post<RecertificationResponse>(
      `${API_CONFIG.baseUrl}/cases/${encodeURIComponent(caseNumber)}/recertifications`,
      { selfAttestedIncome, householdSize }
    );
  }

  getAllRecertifications(): Observable<RecertificationResponse[]> {
    return this.http.get<RecertificationResponse[]>(`${API_CONFIG.baseUrl}/cases/recertifications`);
  }

  processRecertification(
    recertUuid: string,
    approved: boolean,
    renewedMonthlyBenefit: number,
    renewalMonths = 6
  ): Observable<RecertificationResponse> {
    return this.http.post<RecertificationResponse>(
      `${API_CONFIG.baseUrl}/cases/recertifications/${encodeURIComponent(recertUuid)}/process`,
      { approved, renewedMonthlyBenefit, renewalMonths }
    );
  }
}
