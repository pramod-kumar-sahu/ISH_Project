package com.ish.document.controller;

import com.ish.document.dto.request.ReviewDocumentRequest;
import com.ish.document.dto.response.DocumentMetadataResponse;
import com.ish.document.entity.DocumentType;
import com.ish.document.service.DocumentCorrespondenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Document Vault", description = "Citizen Document Uploads, SHA-256 Integrity Vault & Caseworker Document Verification")
public class DocumentController {

    private final DocumentCorrespondenceService documentService;

    @GetMapping("/health")
    @Operation(summary = "Service health check")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "service", "document-correspondence-service",
                "status", "UP",
                "timestamp", Instant.now().toString()
        ));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Upload verification document with SHA-256 checksum & MIME guard")
    public ResponseEntity<DocumentMetadataResponse> upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam(value = "applicationNumber", required = false) String applicationNumber,
            @RequestParam(value = "caseNumber", required = false) String caseNumber) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.uploadDocument(file, documentType, applicationNumber, caseNumber));
    }

    @GetMapping("/my-documents")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List uploaded documents owned by authenticated citizen")
    public ResponseEntity<List<DocumentMetadataResponse>> myDocuments() {
        return ResponseEntity.ok(documentService.getMyDocuments());
    }

    @GetMapping("/application/{applicationNumber}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List uploaded documents linked to an application")
    public ResponseEntity<List<DocumentMetadataResponse>> byApplication(@PathVariable String applicationNumber) {
        return ResponseEntity.ok(documentService.getDocumentsForApplication(applicationNumber));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "List all uploaded documents for casework verification queue")
    public ResponseEntity<List<DocumentMetadataResponse>> listAll() {
        return ResponseEntity.ok(documentService.listAllDocuments());
    }

    @GetMapping("/{documentUuid}/download")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Download document binary by UUID")
    public ResponseEntity<Resource> download(@PathVariable String documentUuid) {
        DocumentMetadataResponse meta = documentService.getDocumentMetadata(documentUuid);
        Resource resource = documentService.downloadDocument(documentUuid);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + meta.getOriginalFilename() + "\"")
                .body(resource);
    }

    @PatchMapping("/{documentUuid}/review")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "Mark document as VERIFIED or REJECTED with review notes")
    public ResponseEntity<DocumentMetadataResponse> review(
            @PathVariable String documentUuid,
            @Valid @RequestBody ReviewDocumentRequest request) {
        return ResponseEntity.ok(documentService.reviewDocument(documentUuid, request));
    }
}
