import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { IntakeService } from './intake.service';

describe('IntakeService', () => {
  let service: IntakeService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(IntakeService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should call POST /api/v1/applications when creating a draft', () => {
    service.createApplication({
      firstName: 'John',
      lastName: 'Doe',
      ssn: '999-12-4455',
      dateOfBirth: '1990-01-01',
      gender: 'MALE',
      residentialAddressLine1: '100 Main St',
      city: 'Springfield',
      state: 'IL',
      zipCode: '62701',
      county: 'Sangamon',
      phoneNumber: '555-0100',
      email: 'john@ish.test',
      programsRequested: ['SNAP'],
      usCitizen: true,
      pregnant: false,
      disabled: false
    }).subscribe();

    const req = httpMock.expectOne('/api/v1/applications');
    expect(req.request.method).toBe('POST');
    req.flush({ applicationNumber: 'APP-2026-10001' });
  });

  it('should call GET /api/v1/applications/status/:appNumber', () => {
    service.getApplicationStatus('APP-2026-10001').subscribe();
    const req = httpMock.expectOne('/api/v1/applications/status/APP-2026-10001');
    expect(req.request.method).toBe('GET');
    req.flush({ applicationNumber: 'APP-2026-10001', status: 'SUBMITTED' });
  });
});
