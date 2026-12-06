import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  CorrespondenceNoticeResponse,
  DeliveryChannel,
  DocumentMetadataResponse,
  DocumentType,
  NoticeTemplateCode
} from '../../core/models/document.models';
import { AuthService } from '../../core/services/auth.service';
import { DocumentService } from '../../core/services/document.service';

@Component({
  selector: 'app-document-workbench',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './document-workbench.component.html'
})
export class DocumentWorkbenchComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly docService = inject(DocumentService);
  readonly authService = inject(AuthService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly selectedFile = signal<File | null>(null);

  readonly myDocuments = signal<DocumentMetadataResponse[]>([]);
  readonly allDocuments = signal<DocumentMetadataResponse[]>([]);
  readonly inboxNotices = signal<CorrespondenceNoticeResponse[]>([]);

  readonly uploadForm = this.fb.nonNullable.group({
    documentType: ['INCOME_PAYSTUB' as DocumentType, Validators.required],
    applicationNumber: ['APP-2026-70001'],
    caseNumber: ['']
  });

  readonly noticeForm = this.fb.nonNullable.group({
    citizenUsername: ['citizen.one', Validators.required],
    caseNumber: ['CASE-2026-70001'],
    templateCode: ['APPROVAL_NOTICE' as NoticeTemplateCode, Validators.required],
    deliveryChannel: ['PORTAL_INBOX' as DeliveryChannel, Validators.required]
  });

  readonly isStaff = () =>
    this.authService.hasAnyRole(['ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_QA_AUDITOR', 'ROLE_SYS_ADMIN']);

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    this.docService.getMyDocuments().subscribe({
      next: (rows) => this.myDocuments.set(rows),
      error: () => {}
    });
    this.docService.getMyInbox().subscribe({
      next: (rows) => this.inboxNotices.set(rows),
      error: () => {}
    });
    if (this.isStaff()) {
      this.docService.listAllDocuments().subscribe({
        next: (rows) => this.allDocuments.set(rows),
        error: () => {}
      });
    }
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.selectedFile.set(input.files[0]);
    }
  }

  upload(): void {
    const file = this.selectedFile();
    if (!file) {
      this.errorMessage.set('Please select a PDF, PNG, JPEG, or TXT document first.');
      return;
    }
    const { documentType, applicationNumber, caseNumber } = this.uploadForm.getRawValue();
    this.loading.set(true);
    this.errorMessage.set(null);
    this.docService.uploadDocument(file, documentType, applicationNumber || undefined, caseNumber || undefined).subscribe({
      next: (doc) => {
        this.loading.set(false);
        this.selectedFile.set(null);
        this.successMessage.set(`Uploaded ${doc.originalFilename} (SHA-256: ${doc.sha256Checksum.slice(0, 12)}...).`);
        this.refreshAll();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Document upload failed.');
      }
    });
  }

  verifyDoc(documentUuid: string, verified: boolean): void {
    this.docService
      .reviewDocument(
        documentUuid,
        verified ? 'VERIFIED' : 'REJECTED',
        verified ? 'Verified readable supporting documentation.' : 'Document illegible or mismatched.'
      )
      .subscribe({
        next: () => this.refreshAll(),
        error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Review failed.')
      });
  }

  sendNotice(): void {
    if (this.noticeForm.invalid) return;
    this.loading.set(true);
    this.errorMessage.set(null);
    const v = this.noticeForm.getRawValue();
    this.docService
      .dispatchNotice({
        citizenUsername: v.citizenUsername,
        caseNumber: v.caseNumber || undefined,
        templateCode: v.templateCode,
        deliveryChannel: v.deliveryChannel
      })
      .subscribe({
        next: (n) => {
          this.loading.set(false);
          this.successMessage.set(`Dispatched ${n.templateCode} notice (${n.deliveryChannel}) to ${n.citizenUsername}.`);
          this.refreshAll();
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMessage.set(err?.error?.detail ?? 'Notice dispatch failed.');
        }
      });
  }

  markRead(noticeUuid: string): void {
    this.docService.markNoticeRead(noticeUuid).subscribe({
      next: () => this.refreshAll(),
      error: () => {}
    });
  }
}
