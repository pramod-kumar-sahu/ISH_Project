import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EligibilityService } from './eligibility.service';

describe('EligibilityService', () => {
  let service: EligibilityService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(EligibilityService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should evaluate official eligibility via gateway endpoint', () => {
    service.evaluateOfficial({
      applicationNumber: 'APP-2026-40001',
      programs: ['MEDICAID', 'SNAP'],
      householdSize: 3,
      dependentChildrenCount: 1,
      grossEarnedMonthlyIncome: 1500,
      unearnedMonthlyIncome: 0,
      monthlyShelterExpense: 700,
      countableAssets: 450,
      elderlyOrDisabledPresent: false,
      verificationPending: false,
      fplYear: 2026
    }).subscribe();

    const req = httpMock.expectOne('/api/v1/eligibility/evaluate');
    expect(req.request.method).toBe('POST');
    req.flush({
      applicationNumber: 'APP-2026-40001',
      simulation: false,
      fplYear: 2026,
      totalMonthlyBenefit: 450,
      supervisorApprovalRequired: false,
      determinations: [],
      evaluatedAt: '2026-12-06T00:00:00Z'
    });
  });

  it('should fetch 2026 FPL guidelines', () => {
    service.getFplGuidelines(2026).subscribe();
    const req = httpMock.expectOne('/api/v1/rules/fpl?year=2026');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });
});
