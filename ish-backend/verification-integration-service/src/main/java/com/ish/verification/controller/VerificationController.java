package com.ish.verification.controller;

import com.ish.common.security.util.SecurityContextHelper;
import com.ish.verification.dto.request.TriggerVerificationRequest;
import com.ish.verification.dto.request.VerificationOverrideRequest;
import com.ish.verification.dto.response.VerificationCheckResponse;
import com.ish.verification.dto.response.VerificationReportResponse;
import com.ish.verification.service.VerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/verifications")
@RequiredArgsConstructor
@Tag(name = "External Verifications", description = "Synthetic SSA, Wage Clearinghouse, and Asset Registry verification endpoints")
public class VerificationController {

    private final VerificationService verificationService;

    @Value("${spring.application.name:verification-integration-service}")
    private String serviceName;

    @GetMapping("/health")
    @Operation(summary = "Verification Service Health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", serviceName,
                "timestamp", Instant.now().toString()
        ));
    }

    @PostMapping("/trigger")
    @PreAuthorize("hasAnyAuthority('ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_SYS_ADMIN', 'ROLE_CITIZEN', 'APP_SUBMIT')")
    @Operation(summary = "Trigger Automated External Verifications", description = "Invokes synthetic SSA, Wage, and Asset adapters with Resilience4j fault tolerance")
    public ResponseEntity<VerificationReportResponse> triggerVerifications(
            @Valid @RequestBody TriggerVerificationRequest request) {
        return ResponseEntity.ok(verificationService.triggerVerifications(
                request, SecurityContextHelper.getCurrentUsername()));
    }

    @GetMapping("/application/{applicationNumber}")
    @PreAuthorize("hasAnyAuthority('ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_QA_AUDITOR', 'ROLE_SYS_ADMIN', 'ROLE_APPEALS_OFFICER')")
    @Operation(summary = "Get Verification Report for Application")
    public ResponseEntity<VerificationReportResponse> getVerificationReport(
            @PathVariable String applicationNumber) {
        return ResponseEntity.ok(verificationService.getVerificationReport(applicationNumber));
    }

    @PostMapping("/{requestUuid}/override")
    @PreAuthorize("hasAnyAuthority('ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_SYS_ADMIN')")
    @Operation(summary = "Record Verification Discrepancy Override")
    public ResponseEntity<VerificationCheckResponse> overrideVerification(
            @PathVariable String requestUuid,
            @Valid @RequestBody VerificationOverrideRequest request) {
        return ResponseEntity.ok(verificationService.overrideVerification(
                requestUuid, request, SecurityContextHelper.getCurrentUsername()));
    }
}
