import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import {
  AuditLogResponse,
  CreateUserRequest,
  PagedResponse,
  RoleResponse,
  SystemStatusResponse,
  UpdateUserRolesRequest,
  UpdateUserStatusRequest,
  UserResponse
} from '../models/auth.models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  searchUsers(params: {
    search?: string;
    role?: string;
    active?: boolean | null;
    page?: number;
    size?: number;
  }): Observable<PagedResponse<UserResponse>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? 10));

    if (params.search) {
      httpParams = httpParams.set('search', params.search);
    }
    if (params.role) {
      httpParams = httpParams.set('role', params.role);
    }
    if (params.active !== null && params.active !== undefined) {
      httpParams = httpParams.set('active', String(params.active));
    }

    return this.http.get<PagedResponse<UserResponse>>(`${API_CONFIG.baseUrl}/users`, {
      params: httpParams
    });
  }

  createUser(payload: CreateUserRequest): Observable<UserResponse> {
    return this.http.post<UserResponse>(`${API_CONFIG.baseUrl}/users`, payload);
  }

  updateUserRoles(userUuid: string, payload: UpdateUserRolesRequest): Observable<UserResponse> {
    return this.http.put<UserResponse>(`${API_CONFIG.baseUrl}/users/${userUuid}/roles`, payload);
  }

  updateUserStatus(userUuid: string, payload: UpdateUserStatusRequest): Observable<UserResponse> {
    return this.http.patch<UserResponse>(`${API_CONFIG.baseUrl}/users/${userUuid}/status`, payload);
  }

  listRoles(): Observable<RoleResponse[]> {
    return this.http.get<RoleResponse[]>(`${API_CONFIG.baseUrl}/roles`);
  }

  searchAuditLogs(params: {
    actorId?: string;
    actionType?: string;
    correlationId?: string;
    page?: number;
    size?: number;
  }): Observable<PagedResponse<AuditLogResponse>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? 10));

    if (params.actorId) {
      httpParams = httpParams.set('actorId', params.actorId);
    }
    if (params.actionType) {
      httpParams = httpParams.set('actionType', params.actionType);
    }
    if (params.correlationId) {
      httpParams = httpParams.set('correlationId', params.correlationId);
    }

    return this.http.get<PagedResponse<AuditLogResponse>>(`${API_CONFIG.baseUrl}/audit/logs`, {
      params: httpParams
    });
  }

  getSystemStatus(): Observable<SystemStatusResponse> {
    return this.http.get<SystemStatusResponse>(`${API_CONFIG.baseUrl}/admin/system-status`);
  }
}
