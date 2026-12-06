import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AnalyticsService } from './analytics.service';

describe('AnalyticsService', () => {
  let service: AnalyticsService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AnalyticsService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should fetch executive KPI dashboard', () => {
    service.getDashboard().subscribe();
    const req = httpMock.expectOne('/api/v1/analytics/dashboard');
    expect(req.request.method).toBe('GET');
    req.flush({ totalApplicationsSubmitted: 415, programBreakdown: [], timeSeries: [] });
  });

  it('should request RFC-4180 CSV report export', () => {
    service.exportCsv().subscribe();
    const req = httpMock.expectOne('/api/v1/analytics/export/csv');
    expect(req.request.method).toBe('GET');
    req.flush('metric_date,program_type\n');
  });
});
