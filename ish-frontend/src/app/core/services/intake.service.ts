import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import { PagedResponse } from '../models/auth.models';
import {
  AddAssetRequest,
  AddExpenseRequest,
  AddHouseholdMemberRequest,
  AddIncomeRequest,
  ApplicationResponse,
  ApplicationStatusResponse,
  AssetResponse,
  CreateApplicationRequest,
  ExpenseResponse,
  HouseholdMemberResponse,
  IncomeResponse,
  SubmitApplicationRequest
} from '../models/intake.models';

@Injectable({ providedIn: 'root' })
export class IntakeService {
  private readonly http = inject(HttpClient);

  createApplication(payload: CreateApplicationRequest): Observable<ApplicationResponse> {
    return this.http.post<ApplicationResponse>(`${API_CONFIG.baseUrl}/applications`, payload);
  }

  listMyApplications(page = 0, size = 10): Observable<PagedResponse<ApplicationResponse>> {
    const params = new HttpParams().set('page', String(page)).set('size', String(size));
    return this.http.get<PagedResponse<ApplicationResponse>>(`${API_CONFIG.baseUrl}/applications/mine`, { params });
  }

  getApplication(appNumber: string): Observable<ApplicationResponse> {
    return this.http.get<ApplicationResponse>(`${API_CONFIG.baseUrl}/applications/${appNumber}`);
  }

  getApplicationStatus(appNumber: string): Observable<ApplicationStatusResponse> {
    return this.http.get<ApplicationStatusResponse>(`${API_CONFIG.baseUrl}/applications/status/${appNumber}`);
  }

  addHouseholdMember(appNumber: string, payload: AddHouseholdMemberRequest): Observable<HouseholdMemberResponse> {
    return this.http.post<HouseholdMemberResponse>(
      `${API_CONFIG.baseUrl}/applications/${appNumber}/household-members`,
      payload
    );
  }

  addIncome(appNumber: string, payload: AddIncomeRequest): Observable<IncomeResponse> {
    return this.http.post<IncomeResponse>(
      `${API_CONFIG.baseUrl}/applications/${appNumber}/incomes`,
      payload
    );
  }

  addAsset(appNumber: string, payload: AddAssetRequest): Observable<AssetResponse> {
    return this.http.post<AssetResponse>(
      `${API_CONFIG.baseUrl}/applications/${appNumber}/assets`,
      payload
    );
  }

  addExpense(appNumber: string, payload: AddExpenseRequest): Observable<ExpenseResponse> {
    return this.http.post<ExpenseResponse>(
      `${API_CONFIG.baseUrl}/applications/${appNumber}/expenses`,
      payload
    );
  }

  submitApplication(appNumber: string, payload: SubmitApplicationRequest): Observable<ApplicationResponse> {
    return this.http.post<ApplicationResponse>(
      `${API_CONFIG.baseUrl}/applications/${appNumber}/submit`,
      payload
    );
  }
}
