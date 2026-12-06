import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import { DailyMetricRow, ExecutiveDashboardResponse } from '../models/analytics.models';

@Injectable({
  providedIn: 'root'
})
export class AnalyticsService {
  private readonly http = inject(HttpClient);

  getDashboard(): Observable<ExecutiveDashboardResponse> {
    return this.http.get<ExecutiveDashboardResponse>(`${API_CONFIG.baseUrl}/analytics/dashboard`);
  }

  recordMetric(payload: DailyMetricRow): Observable<DailyMetricRow> {
    return this.http.post<DailyMetricRow>(`${API_CONFIG.baseUrl}/analytics/metrics/record`, payload);
  }

  exportCsv(): Observable<string> {
    return this.http.get(`${API_CONFIG.baseUrl}/analytics/export/csv`, { responseType: 'text' });
  }
}
