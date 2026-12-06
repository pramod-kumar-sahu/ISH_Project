import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import {
  CorrespondenceNoticeResponse,
  DeliveryChannel,
  DocumentMetadataResponse,
  DocumentType,
  DocumentVerificationStatus,
  NoticeTemplateCode
} from '../models/document.models';

@Injectable({
  providedIn: 'root'
})
export class DocumentService {
  private readonly http = inject(HttpClient);

  uploadDocument(
    file: File,
    documentType: DocumentType,
    applicationNumber?: string,
    caseNumber?: string
  ): Observable<DocumentMetadataResponse> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('documentType', documentType);
    if (applicationNumber) formData.append('applicationNumber', applicationNumber);
    if (caseNumber) formData.append('caseNumber', caseNumber);
    return this.http.post<DocumentMetadataResponse>(`${API_CONFIG.baseUrl}/documents/upload`, formData);
  }

  getMyDocuments(): Observable<DocumentMetadataResponse[]> {
    return this.http.get<DocumentMetadataResponse[]>(`${API_CONFIG.baseUrl}/documents/my-documents`);
  }

  listAllDocuments(): Observable<DocumentMetadataResponse[]> {
    return this.http.get<DocumentMetadataResponse[]>(`${API_CONFIG.baseUrl}/documents`);
  }

  reviewDocument(
    documentUuid: string,
    status: DocumentVerificationStatus,
    reviewNotes: string
  ): Observable<DocumentMetadataResponse> {
    return this.http.patch<DocumentMetadataResponse>(
      `${API_CONFIG.baseUrl}/documents/${encodeURIComponent(documentUuid)}/review`,
      { status, reviewNotes }
    );
  }

  getMyInbox(): Observable<CorrespondenceNoticeResponse[]> {
    return this.http.get<CorrespondenceNoticeResponse[]>(`${API_CONFIG.baseUrl}/notices/my-inbox`);
  }

  markNoticeRead(noticeUuid: string): Observable<CorrespondenceNoticeResponse> {
    return this.http.patch<CorrespondenceNoticeResponse>(
      `${API_CONFIG.baseUrl}/notices/${encodeURIComponent(noticeUuid)}/read`,
      {}
    );
  }

  dispatchNotice(payload: {
    caseNumber?: string;
    applicationNumber?: string;
    citizenUsername: string;
    templateCode: NoticeTemplateCode;
    deliveryChannel: DeliveryChannel;
  }): Observable<CorrespondenceNoticeResponse> {
    return this.http.post<CorrespondenceNoticeResponse>(`${API_CONFIG.baseUrl}/notices/dispatch`, payload);
  }
}
