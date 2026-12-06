package com.ish.document.dto.response;

import com.ish.document.entity.DocumentType;
import com.ish.document.entity.DocumentVerificationStatus;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentMetadataResponse {

    private String documentUuid;
    private String applicationNumber;
    private String caseNumber;
    private String citizenUsername;
    private DocumentType documentType;
    private String originalFilename;
    private String contentType;
    private long fileSizeBytes;
    private String sha256Checksum;
    private DocumentVerificationStatus verificationStatus;
    private String reviewedBy;
    private String reviewNotes;
    private Instant uploadedAt;
}
