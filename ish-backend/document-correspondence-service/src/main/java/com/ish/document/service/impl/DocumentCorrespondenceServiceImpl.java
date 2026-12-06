package com.ish.document.service.impl;

import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.common.security.util.SecurityContextHelper;
import com.ish.document.dto.request.DispatchNoticeRequest;
import com.ish.document.dto.request.ReviewDocumentRequest;
import com.ish.document.dto.response.CorrespondenceNoticeResponse;
import com.ish.document.dto.response.DocumentMetadataResponse;
import com.ish.document.entity.*;
import com.ish.document.event.CorrespondenceEventPublisher;
import com.ish.document.repository.CorrespondenceNoticeRepository;
import com.ish.document.repository.DocumentMetadataRepository;
import com.ish.document.service.DocumentCorrespondenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class DocumentCorrespondenceServiceImpl implements DocumentCorrespondenceService {

    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "text/plain"
    );

    private final DocumentMetadataRepository documentRepository;
    private final CorrespondenceNoticeRepository noticeRepository;
    private final CorrespondenceEventPublisher eventPublisher;
    private final Path storageRoot;

    public DocumentCorrespondenceServiceImpl(
            DocumentMetadataRepository documentRepository,
            CorrespondenceNoticeRepository noticeRepository,
            CorrespondenceEventPublisher eventPublisher,
            @Value("${ish.documents.storage-path}") String storagePath) {
        this.documentRepository = documentRepository;
        this.noticeRepository = noticeRepository;
        this.eventPublisher = eventPublisher;
        this.storageRoot = Paths.get(storagePath).toAbsolutePath().normalize();
    }

    @Override
    @Transactional
    public DocumentMetadataResponse uploadDocument(MultipartFile file,
                                                   DocumentType documentType,
                                                   String applicationNumber,
                                                   String caseNumber) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleViolationException("Uploaded document file cannot be empty.");
        }

        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        if (!ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new BusinessRuleViolationException(
                    "Unsupported file type '" + contentType + "'. Allowed: PDF, PNG, JPEG, or TXT.");
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.bin");
        if (originalName.contains("..")) {
            throw new BusinessRuleViolationException("Invalid filename path traversal sequence detected.");
        }

        String docUuid = UUID.randomUUID().toString();
        String sha256;
        Path targetFile;
        try {
            Files.createDirectories(storageRoot);
            byte[] bytes = file.getBytes();
            sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            targetFile = storageRoot.resolve(docUuid + "_" + originalName.replaceAll("[^a-zA-Z0-9._-]", "_"));
            Files.write(targetFile, bytes);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Failed storing uploaded document safely", ex);
        }

        DocumentMetadata saved = documentRepository.save(DocumentMetadata.builder()
                .documentUuid(docUuid)
                .applicationNumber(applicationNumber)
                .caseNumber(caseNumber)
                .citizenUsername(currentUsername())
                .documentType(documentType)
                .originalFilename(originalName)
                .contentType(contentType)
                .fileSizeBytes(file.getSize())
                .sha256Checksum(sha256)
                .storagePath(targetFile.toString())
                .verificationStatus(DocumentVerificationStatus.UPLOADED)
                .build());

        log.info("Stored document {} ({}, {} bytes, sha256={}...) for user={}",
                docUuid, originalName, file.getSize(), sha256.substring(0, 12), saved.getCitizenUsername());
        return toDocResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadDocument(String documentUuid) {
        DocumentMetadata doc = findDocOrThrow(documentUuid);
        enforceOwnerOrStaff(doc.getCitizenUsername());
        Path path = Paths.get(doc.getStoragePath());
        if (!Files.exists(path)) {
            throw new ResourceNotFoundException("Stored document binary", "documentUuid", documentUuid);
        }
        return new PathResource(path);
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentMetadataResponse getDocumentMetadata(String documentUuid) {
        DocumentMetadata doc = findDocOrThrow(documentUuid);
        enforceOwnerOrStaff(doc.getCitizenUsername());
        return toDocResponse(doc);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentMetadataResponse> getMyDocuments() {
        return documentRepository.findByCitizenUsernameOrderByUploadedAtDesc(currentUsername())
                .stream()
                .map(this::toDocResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentMetadataResponse> getDocumentsForApplication(String applicationNumber) {
        return documentRepository.findByApplicationNumberOrderByUploadedAtDesc(applicationNumber.trim())
                .stream()
                .filter(d -> isStaff() || currentUsername().equalsIgnoreCase(d.getCitizenUsername()))
                .map(this::toDocResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentMetadataResponse> listAllDocuments() {
        return documentRepository.findAllByOrderByUploadedAtDesc()
                .stream()
                .map(this::toDocResponse)
                .toList();
    }

    @Override
    @Transactional
    public DocumentMetadataResponse reviewDocument(String documentUuid, ReviewDocumentRequest request) {
        DocumentMetadata doc = findDocOrThrow(documentUuid);
        doc.setVerificationStatus(request.getStatus());
        doc.setReviewedBy(currentUsername());
        doc.setReviewNotes(request.getReviewNotes());
        return toDocResponse(documentRepository.save(doc));
    }

    @Override
    @Transactional
    public CorrespondenceNoticeResponse dispatchNotice(DispatchNoticeRequest request) {
        String subject = (request.getCustomSubject() != null && !request.getCustomSubject().isBlank())
                ? request.getCustomSubject()
                : defaultSubject(request.getTemplateCode(), request.getCaseNumber(), request.getApplicationNumber());

        String body = renderTemplateBody(request);
        CorrespondenceNotice notice = noticeRepository.save(CorrespondenceNotice.builder()
                .caseNumber(request.getCaseNumber())
                .applicationNumber(request.getApplicationNumber())
                .citizenUsername(request.getCitizenUsername().trim())
                .templateCode(request.getTemplateCode())
                .subject(subject)
                .bodyRendered(body)
                .deliveryChannel(request.getDeliveryChannel() != null ? request.getDeliveryChannel() : DeliveryChannel.PORTAL_INBOX)
                .deliveryStatus("DELIVERED")
                .dispatchedBy(currentUsername())
                .build());

        eventPublisher.publishNoticeDispatched(notice);
        log.info("Dispatched {} notice ({}) to {} via {}",
                notice.getTemplateCode(), notice.getNoticeUuid(), notice.getCitizenUsername(), notice.getDeliveryChannel());
        return toNoticeResponse(notice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CorrespondenceNoticeResponse> getMyInboxNotices() {
        return noticeRepository.findByCitizenUsernameOrderByCreatedAtDesc(currentUsername())
                .stream()
                .map(this::toNoticeResponse)
                .toList();
    }

    @Override
    @Transactional
    public CorrespondenceNoticeResponse markNoticeRead(String noticeUuid) {
        CorrespondenceNotice notice = noticeRepository.findByNoticeUuid(noticeUuid)
                .orElseThrow(() -> new ResourceNotFoundException("CorrespondenceNotice", "noticeUuid", noticeUuid));
        enforceOwnerOrStaff(notice.getCitizenUsername());
        notice.setDeliveryStatus("READ");
        if (notice.getReadAt() == null) {
            notice.setReadAt(Instant.now());
        }
        return toNoticeResponse(noticeRepository.save(notice));
    }

    private DocumentMetadata findDocOrThrow(String documentUuid) {
        return documentRepository.findByDocumentUuid(documentUuid)
                .orElseThrow(() -> new ResourceNotFoundException("DocumentMetadata", "documentUuid", documentUuid));
    }

    private void enforceOwnerOrStaff(String ownerUsername) {
        if (!isStaff() && !currentUsername().equalsIgnoreCase(ownerUsername)) {
            throw new AccessDeniedException("You do not have permission to access this document or notice.");
        }
    }

    private boolean isStaff() {
        return SecurityContextHelper.hasRole("ROLE_CASEWORKER")
                || SecurityContextHelper.hasRole("ROLE_SUPERVISOR")
                || SecurityContextHelper.hasRole("ROLE_QA_AUDITOR")
                || SecurityContextHelper.hasRole("ROLE_SYS_ADMIN");
    }

    private String currentUsername() {
        String u = SecurityContextHelper.getCurrentUsername();
        return u != null ? u : "SYSTEM";
    }

    private String defaultSubject(NoticeTemplateCode code, String caseNo, String appNo) {
        String ref = caseNo != null ? caseNo : (appNo != null ? appNo : "Benefit Account");
        return switch (code) {
            case APP_RECEIVED -> "ISH Notice: Application Received (" + ref + ")";
            case APPROVAL_NOTICE -> "ISH Official Notice of Benefit Approval (" + ref + ")";
            case DENIAL_NOTICE -> "ISH Official Notice of Eligibility Determination (" + ref + ")";
            case RECERT_REMINDER -> "ISH Action Required: Upcoming Benefit Recertification (" + ref + ")";
            case CHANGE_CONFIRMATION -> "ISH Confirmation: Reported Circumstance Change Recorded (" + ref + ")";
            case APPEAL_DECISION -> "ISH Official Hearing & Appeal Decision (" + ref + ")";
        };
    }

    private String renderTemplateBody(DispatchNoticeRequest req) {
        String extra = req.getTemplateVariables() != null && !req.getTemplateVariables().isEmpty()
                ? " Details: " + req.getTemplateVariables()
                : "";
        return switch (req.getTemplateCode()) {
            case APPROVAL_NOTICE -> "Dear " + req.getCitizenUsername()
                    + ", your public assistance benefits have been approved and certified under reference "
                    + (req.getCaseNumber() != null ? req.getCaseNumber() : req.getApplicationNumber()) + "." + extra;
            case DENIAL_NOTICE -> "Dear " + req.getCitizenUsername()
                    + ", a formal eligibility decision has been issued. You have the right to request a Fair Hearing within 30 days." + extra;
            case RECERT_REMINDER -> "Dear " + req.getCitizenUsername()
                    + ", your benefit certification period is nearing renewal. Please submit updated income verification." + extra;
            case CHANGE_CONFIRMATION -> "Dear " + req.getCitizenUsername()
                    + ", we have recorded your reported household or income change for case review." + extra;
            case APPEAL_DECISION -> "Dear " + req.getCitizenUsername()
                    + ", a formal determination has been entered for your submitted appeal." + extra;
            case APP_RECEIVED -> "Dear " + req.getCitizenUsername()
                    + ", we have received your benefits application (" + req.getApplicationNumber() + ")." + extra;
        };
    }

    private DocumentMetadataResponse toDocResponse(DocumentMetadata d) {
        return DocumentMetadataResponse.builder()
                .documentUuid(d.getDocumentUuid())
                .applicationNumber(d.getApplicationNumber())
                .caseNumber(d.getCaseNumber())
                .citizenUsername(d.getCitizenUsername())
                .documentType(d.getDocumentType())
                .originalFilename(d.getOriginalFilename())
                .contentType(d.getContentType())
                .fileSizeBytes(d.getFileSizeBytes())
                .sha256Checksum(d.getSha256Checksum())
                .verificationStatus(d.getVerificationStatus())
                .reviewedBy(d.getReviewedBy())
                .reviewNotes(d.getReviewNotes())
                .uploadedAt(d.getUploadedAt())
                .build();
    }

    private CorrespondenceNoticeResponse toNoticeResponse(CorrespondenceNotice n) {
        return CorrespondenceNoticeResponse.builder()
                .noticeUuid(n.getNoticeUuid())
                .caseNumber(n.getCaseNumber())
                .applicationNumber(n.getApplicationNumber())
                .citizenUsername(n.getCitizenUsername())
                .templateCode(n.getTemplateCode())
                .subject(n.getSubject())
                .bodyRendered(n.getBodyRendered())
                .deliveryChannel(n.getDeliveryChannel())
                .deliveryStatus(n.getDeliveryStatus())
                .readAt(n.getReadAt())
                .dispatchedBy(n.getDispatchedBy())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
