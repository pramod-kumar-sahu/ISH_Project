import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PaymentService } from './payment.service';

describe('PaymentService', () => {
  let service: PaymentService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(PaymentService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should retrieve citizen EBT ledger summary', () => {
    service.getMyLedger().subscribe();
    const req = httpMock.expectOne('/api/v1/payments/my-ledger');
    expect(req.request.method).toBe('GET');
    req.flush({ citizenUsername: 'cit.one', totalAvailableBalance: 536, accounts: [], recentTransactions: [] });
  });

  it('should submit idempotent benefit issuance', () => {
    service.postTransaction({
      caseNumber: 'CASE-2026-60001',
      idempotencyKey: 'IDEM-1',
      entryType: 'CREDIT_ISSUED',
      amount: 536,
      billingPeriod: '2026-12'
    }).subscribe();

    const req = httpMock.expectOne('/api/v1/payments/issue');
    expect(req.request.method).toBe('POST');
    req.flush({ transactionUuid: 't-1', balanceAfter: 536, idempotentReplay: false });
  });

  it('should execute capped overpayment recoupment', () => {
    service.executeRecoupment('claim-1', 'IDEM-REC-1', 50, '2026-12').subscribe();
    const req = httpMock.expectOne('/api/v1/payments/overpayments/claim-1/recoup');
    expect(req.request.method).toBe('POST');
    req.flush({ claimUuid: 'claim-1', claimStatus: 'RECOVERING', remainingBalance: 150 });
  });
});
