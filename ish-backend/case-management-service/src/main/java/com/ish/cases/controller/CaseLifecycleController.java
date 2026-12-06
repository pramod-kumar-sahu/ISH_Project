package com.ish.cases.controller;

import com.ish.cases.dto.request.ApproveRecertificationRequest;
import com.ish.cases.dto.request.ReportChangeRequest;
import com.ish.cases.dto.request.ReviewChangeReportRequest;
import com.ish.cases.dto.request.SubmitRecertificationRequest;
import com.ish.cases.dto.response.ChangeReportResponse;
import com.ish.cases.dto.response.RecertificationResponse;
import com.ish.cases.service.CaseLifecycleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cases")
@RequiredArgsConstructor
@Tag(name = "Case Lifecycle & Recertifications", description = "Mid-Certification Change Reporting and Renewal Recertifications")
public class CaseLifecycleController {

    private final CaseLifecycleService lifecycleService;

    @PostMapping("/{caseNumber}/changes")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Report a household or income change on an active benefit case")
    public ResponseEntity<ChangeReportResponse> reportChange(
            @PathVariable String caseNumber,
            @Valid @RequestBody ReportChangeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lifecycleService.reportChange(caseNumber, request));
    }

    @GetMapping("/changes/my-reports")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List change reports submitted for the authenticated citizen")
    public ResponseEntity<List<ChangeReportResponse>> myChanges() {
        return ResponseEntity.ok(lifecycleService.getMyChangeReports());
    }

    @GetMapping("/changes")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "List all submitted change reports for staff review")
    public ResponseEntity<List<ChangeReportResponse>> allChanges() {
        return ResponseEntity.ok(lifecycleService.getAllChangeReports());
    }

    @PatchMapping("/changes/{changeUuid}/review")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Review and apply or reject a reported change")
    public ResponseEntity<ChangeReportResponse> reviewChange(
            @PathVariable String changeUuid,
            @Valid @RequestBody ReviewChangeReportRequest request) {
        return ResponseEntity.ok(lifecycleService.reviewChange(changeUuid, request));
    }

    @PostMapping("/{caseNumber}/recertifications")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Submit periodic recertification packet for a case")
    public ResponseEntity<RecertificationResponse> submitRecert(
            @PathVariable String caseNumber,
            @Valid @RequestBody SubmitRecertificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lifecycleService.submitRecertification(caseNumber, request));
    }

    @GetMapping("/recertifications")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "List recertification requests")
    public ResponseEntity<List<RecertificationResponse>> allRecerts() {
        return ResponseEntity.ok(lifecycleService.getAllRecertifications());
    }

    @PostMapping("/recertifications/{recertUuid}/process")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Approve or deny a case recertification and extend certification window")
    public ResponseEntity<RecertificationResponse> processRecert(
            @PathVariable String recertUuid,
            @Valid @RequestBody ApproveRecertificationRequest request) {
        return ResponseEntity.ok(lifecycleService.processRecertification(recertUuid, request));
    }
}
