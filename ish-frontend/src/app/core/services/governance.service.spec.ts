import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { GovernanceService } from './governance.service';

describe('GovernanceService', () => {
  let service: GovernanceService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(GovernanceService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should file a fair hearing appeal via gateway endpoint', () => {
    service.fileAppeal('CASE-2026-90001', 'Benefit Reduced', 'Rent proof submitted').subscribe();
    const req = httpMock.expectOne('/api/v1/appeals');
    expect(req.request.method).toBe('POST');
    req.flush({ appealUuid: 'app-1', appealStatus: 'FILED' });
  });

  it('should create a citizen support ticket via gateway endpoint', () => {
    service.createSupportTicket('CASE-2026-90001', 'EBT_CARD_ISSUE', 'PIN help', 'Need PIN reset').subscribe();
    const req = httpMock.expectOne('/api/v1/support/tickets');
    expect(req.request.method).toBe('POST');
    req.flush({ ticketUuid: 't-1', ticketStatus: 'OPEN' });
  });
});
