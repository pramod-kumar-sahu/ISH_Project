import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import {
  TriggerVerificationRequest,
  VerificationCheckResponse,
  VerificationReportResponse
} from '../models/verification.models';

@Injectable({ providedIn: 'root' })
export class VerificationService {
  private readonly http = inject(HttpClient);

  triggerVerifications(payload: TriggerVerificationRequest): Observable<VerificationReportResponse> {
    return this.http.post<VerificationReportResponse>(`${API_CONFIG.baseUrl}/verifications/trigger`, payload);
  }

  getVerificationReport(applicationNumber: string): Observable<VerificationReportResponse> {
    return this.http.get<VerificationReportResponse>(
      `${API_CONFIG.baseUrl}/verifications/application/${applicationNumber}`
    );
  }

  overrideVerification(requestUuid: string, justification: string): Observable<VerificationCheckResponse> {
    return this.http.post<VerificationCheckResponse>(
      `${API_CONFIG.baseUrl}/verifications/${requestUuid}/override`,
      { justification }
    );
  }
}
