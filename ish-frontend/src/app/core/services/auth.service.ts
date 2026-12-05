import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import {
  AuthTokenResponse,
  LoginRequest,
  RegisterRequest,
  UserResponse
} from '../models/auth.models';

export const ACCESS_TOKEN_KEY = 'ish_access_token';
export const USER_ROLES_KEY = 'ish_user_roles';
export const USER_PROFILE_KEY = 'ish_user_profile';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _currentUser = signal<UserResponse | null>(this.loadStoredUser());
  private readonly _accessToken = signal<string | null>(localStorage.getItem(ACCESS_TOKEN_KEY));

  readonly currentUser = this._currentUser.asReadonly();
  readonly accessToken = this._accessToken.asReadonly();
  readonly isAuthenticated = computed(() => !!this._accessToken());
  readonly roles = computed(() => this._currentUser()?.roles ?? this.loadStoredRoles());
  readonly permissions = computed(() => this._currentUser()?.permissions ?? []);
  readonly isAdmin = computed(() =>
    this.roles().some(r => r === 'ROLE_SYS_ADMIN' || r === 'ROLE_SUPERVISOR')
  );

  login(payload: LoginRequest): Observable<AuthTokenResponse> {
    return this.http
      .post<AuthTokenResponse>(`${API_CONFIG.baseUrl}/auth/login`, payload, {
        withCredentials: true
      })
      .pipe(tap(response => this.setSession(response)));
  }

  register(payload: RegisterRequest): Observable<UserResponse> {
    return this.http.post<UserResponse>(`${API_CONFIG.baseUrl}/auth/register`, payload);
  }

  refreshToken(): Observable<AuthTokenResponse> {
    return this.http
      .post<AuthTokenResponse>(`${API_CONFIG.baseUrl}/auth/refresh`, {}, {
        withCredentials: true
      })
      .pipe(tap(response => this.setSession(response)));
  }

  loadProfile(): Observable<UserResponse> {
    return this.http
      .get<UserResponse>(`${API_CONFIG.baseUrl}/users/me`)
      .pipe(
        tap(user => {
          this._currentUser.set(user);
          localStorage.setItem(USER_PROFILE_KEY, JSON.stringify(user));
          localStorage.setItem(USER_ROLES_KEY, JSON.stringify(user.roles));
        })
      );
  }

  logout(redirect = true): void {
    const token = this._accessToken();
    if (token) {
      this.http
        .post<void>(`${API_CONFIG.baseUrl}/auth/logout`, {}, { withCredentials: true })
        .subscribe({
          error: () => {
            // Clear local session regardless of server response
          }
        });
    }
    this.clearSession();
    if (redirect) {
      this.router.navigate(['/auth/login']);
    }
  }

  hasAnyRole(requiredRoles: string[]): boolean {
    if (!requiredRoles || requiredRoles.length === 0) {
      return true;
    }
    const activeRoles = this.roles();
    return requiredRoles.some(role => activeRoles.includes(role));
  }

  clearSession(): void {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(USER_ROLES_KEY);
    localStorage.removeItem(USER_PROFILE_KEY);
    this._accessToken.set(null);
    this._currentUser.set(null);
  }

  private setSession(response: AuthTokenResponse): void {
    localStorage.setItem(ACCESS_TOKEN_KEY, response.accessToken);
    localStorage.setItem(USER_ROLES_KEY, JSON.stringify(response.user.roles));
    localStorage.setItem(USER_PROFILE_KEY, JSON.stringify(response.user));
    this._accessToken.set(response.accessToken);
    this._currentUser.set(response.user);
  }

  private loadStoredUser(): UserResponse | null {
    const raw = localStorage.getItem(USER_PROFILE_KEY);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as UserResponse;
    } catch {
      return null;
    }
  }

  private loadStoredRoles(): string[] {
    const raw = localStorage.getItem(USER_ROLES_KEY);
    if (!raw) {
      return [];
    }
    try {
      return JSON.parse(raw) as string[];
    } catch {
      return [];
    }
  }
}
