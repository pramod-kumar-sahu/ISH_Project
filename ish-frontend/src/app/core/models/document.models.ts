export type DocumentType = 'IDENTITY_ID' | 'INCOME_PAYSTUB' | 'UTILITY_BILL' | 'RENT_RECEIPT' | 'MEDICAL_PROOF' | 'APPEAL_EVIDENCE';
export type DocumentVerificationStatus = 'UPLOADED' | 'UNDER_REVIEW' | 'VERIFIED' | 'REJECTED';
export type DeliveryChannel = 'PORTAL_INBOX' | 'EMAIL' | 'SMS';
export type NoticeTemplateCode = 'APP_RECEIVED' | 'APPROVAL_NOTICE' | 'DENIAL_NOTICE' | 'RECERT_REMINDER' | 'CHANGE_CONFIRMATION' | 'APPEAL_DECISION';

export interface DocumentMetadataResponse {
  documentUuid: string;
  applicationNumber?: string;
  caseNumber?: string;
  citizenUsername: string;
  documentType: DocumentType;
  originalFilename: string;
  contentType: string;
  fileSizeBytes: number;
  sha256Checksum: string;
  verificationStatus: DocumentVerificationStatus;
  reviewedBy?: string;
  reviewNotes?: string;
  uploadedAt: string;
}

export interface CorrespondenceNoticeResponse {
  noticeUuid: string;
  caseNumber?: string;
  applicationNumber?: string;
  citizenUsername: string;
  templateCode: NoticeTemplateCode;
  subject: string;
  bodyRendered: string;
  deliveryChannel: DeliveryChannel;
  deliveryStatus: string;
  readAt?: string;
  dispatchedBy: string;
  createdAt: string;
}
