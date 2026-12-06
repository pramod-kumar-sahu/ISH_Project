import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CaseService } from './case.service';

describe('CaseService', () => {
  let service: CaseService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(CaseService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should open a benefit case via gateway endpoint', () => {
    service.openCase({
      applicationNumber: 'APP-2026-50001',
      citizenUsername: 'cit.one',
      primaryApplicantName: 'Alice Smith',
      programType: 'SNAP',
      monthlyBenefitAmount: 450,
      certificationMonths: 6
    }).subscribe();

    const req = httpMock.expectOne('/api/v1/cases');
    expect(req.request.method).toBe('POST');
    req.flush({ caseNumber: 'CASE-2026-10001', caseStatus: 'ACTIVE' });
  });

  it('should submit supervisor approval via gateway endpoint', () => {
    service.supervisorApprove('CASE-2026-10002', true, 'Four-eyes approved').subscribe();
    const req = httpMock.expectOne('/api/v1/cases/CASE-2026-10002/supervisor-approve');
    expect(req.request.method).toBe('POST');
    req.flush({ caseNumber: 'CASE-2026-10002', caseStatus: 'ACTIVE' });
  });

  it('should submit mid-certification change report via gateway endpoint', () => {
    service.reportChange('CASE-2026-10002', {
      changeType: 'INCOME_CHANGE',
      reportedEffectiveDate: '2026-12-06',
      newMonthlyIncome: 600,
      description: 'Hours reduced'
    }).subscribe();
    const req = httpMock.expectOne('/api/v1/cases/CASE-2026-10002/changes');
    expect(req.request.method).toBe('POST');
    req.flush({ changeUuid: 'chg-1', reportStatus: 'SUBMITTED' });
  });
});
