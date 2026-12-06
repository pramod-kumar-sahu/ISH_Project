import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import {
  EligibilityEvaluationResponse,
  EvaluateEligibilityRequest,
  FplGuidelineResponse,
  ProgramDeterminationResponse,
  RuleConfigurationResponse,
  UpdateRuleConfigurationRequest
} from '../models/eligibility.models';

@Injectable({
  providedIn: 'root'
})
export class EligibilityService {
  private readonly http = inject(HttpClient);

  evaluateOfficial(request: EvaluateEligibilityRequest): Observable<EligibilityEvaluationResponse> {
    return this.http.post<EligibilityEvaluationResponse>(`${API_CONFIG.baseUrl}/eligibility/evaluate`, request);
  }

  simulateWhatIf(request: EvaluateEligibilityRequest): Observable<EligibilityEvaluationResponse> {
    return this.http.post<EligibilityEvaluationResponse>(`${API_CONFIG.baseUrl}/eligibility/simulate`, request);
  }

  getDeterminationsByApplication(applicationNumber: string): Observable<ProgramDeterminationResponse[]> {
    return this.http.get<ProgramDeterminationResponse[]>(
      `${API_CONFIG.baseUrl}/eligibility/application/${encodeURIComponent(applicationNumber)}`
    );
  }

  getFplGuidelines(year = 2026): Observable<FplGuidelineResponse[]> {
    return this.http.get<FplGuidelineResponse[]>(`${API_CONFIG.baseUrl}/rules/fpl`, {
      params: { year }
    });
  }

  getActiveRules(): Observable<RuleConfigurationResponse[]> {
    return this.http.get<RuleConfigurationResponse[]>(`${API_CONFIG.baseUrl}/rules/configurations`);
  }

  updateRuleConfiguration(
    ruleKey: string,
    payload: UpdateRuleConfigurationRequest
  ): Observable<RuleConfigurationResponse> {
    return this.http.put<RuleConfigurationResponse>(
      `${API_CONFIG.baseUrl}/rules/configurations/${encodeURIComponent(ruleKey)}`,
      payload
    );
  }
}
