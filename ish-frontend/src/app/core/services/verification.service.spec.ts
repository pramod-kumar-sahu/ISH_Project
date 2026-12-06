import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { VerificationService } from './verification.service';

describe('VerificationService', () => {
  let service: VerificationService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(VerificationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should trigger external verifications via gateway endpoint', () => {
    service.triggerVerifications({
      applicationNumber: 'APP-2026-30001',
      memberUuid: 'mem-1',
      applicantName: 'Alice',
      ssn: '999-12-4455',
      declaredMonthlyIncome: 1200,
      declaredCountableAssets: 300
    }).subscribe();

    const req = httpMock.expectOne('/api/v1/verifications/trigger');
    expect(req.request.method).toBe('POST');
    req.flush({ applicationNumber: 'APP-2026-30001', overallStatus: 'VERIFIED', checks: [] });
  });
});
