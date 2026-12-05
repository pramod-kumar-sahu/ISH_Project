import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService, ACCESS_TOKEN_KEY } from './auth.service';
import { AuthTokenResponse } from '../models/auth.models';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should store session token and roles on login', () => {
    const mockResponse: AuthTokenResponse = {
      accessToken: 'jwt-abc-123',
      tokenType: 'Bearer',
      expiresInSeconds: 900,
      user: {
        userUuid: 'uuid-1',
        username: 'sys.admin',
        email: 'admin@ish.test',
        firstName: 'Sys',
        lastName: 'Admin',
        active: true,
        mfaEnabled: false,
        locked: false,
        roles: ['ROLE_SYS_ADMIN'],
        permissions: ['USER_ADMIN'],
        createdAt: '2026-12-06T00:00:00Z',
        updatedAt: '2026-12-06T00:00:00Z'
      }
    };

    service.login({ usernameOrEmail: 'sys.admin', password: 'Password123!' }).subscribe(res => {
      expect(res.accessToken).toBe('jwt-abc-123');
    });

    const req = httpMock.expectOne('/api/v1/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.withCredentials).toBeTrue();
    req.flush(mockResponse);

    expect(service.isAuthenticated()).toBeTrue();
    expect(service.isAdmin()).toBeTrue();
    expect(localStorage.getItem(ACCESS_TOKEN_KEY)).toBe('jwt-abc-123');
  });

  it('should clear session and call logout endpoint on sign out', () => {
    localStorage.setItem(ACCESS_TOKEN_KEY, 'jwt-abc-123');
    // Re-create injector to pick up existing token
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    service.logout(true);

    const req = httpMock.expectOne('/api/v1/auth/logout');
    expect(req.request.method).toBe('POST');
    req.flush(null, { status: 204, statusText: 'No Content' });

    expect(service.isAuthenticated()).toBeFalse();
    expect(localStorage.getItem(ACCESS_TOKEN_KEY)).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/auth/login']);
  });
});
