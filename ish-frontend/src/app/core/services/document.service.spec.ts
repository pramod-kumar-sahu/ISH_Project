import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { DocumentService } from './document.service';

describe('DocumentService', () => {
  let service: DocumentService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(DocumentService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should fetch citizen official notices inbox', () => {
    service.getMyInbox().subscribe();
    const req = httpMock.expectOne('/api/v1/notices/my-inbox');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('should mark notice as read via gateway endpoint', () => {
    service.markNoticeRead('n-uuid-1').subscribe();
    const req = httpMock.expectOne('/api/v1/notices/n-uuid-1/read');
    expect(req.request.method).toBe('PATCH');
    req.flush({ noticeUuid: 'n-uuid-1', deliveryStatus: 'READ' });
  });
});
