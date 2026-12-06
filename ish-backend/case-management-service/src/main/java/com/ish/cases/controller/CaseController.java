package com.ish.cases.controller;

import com.ish.cases.dto.request.CreateCaseNoteRequest;
import com.ish.cases.dto.request.OpenCaseRequest;
import com.ish.cases.dto.request.SupervisorApprovalRequest;
import com.ish.cases.dto.request.UpdateCaseStatusRequest;
import com.ish.cases.dto.response.BenefitCaseResponse;
import com.ish.cases.dto.response.CaseNoteResponse;
import com.ish.cases.entity.CaseStatus;
import com.ish.cases.service.CaseService;
import com.ish.common.dto.pagination.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/cases")
@RequiredArgsConstructor
@Tag(name = "Benefit Cases", description = "Master Benefit Case Lifecycle, Supervisor Four-Eyes Approvals, and Case Notes")
public class CaseController {

    private final CaseService caseService;

    @GetMapping("/health")
    @Operation(summary = "Service health check")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "service", "case-management-service",
                "status", "UP",
                "timestamp", Instant.now().toString()
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Open and certify a new Benefit Case (requires supervisor sign-off if monthly benefit > $1,000)")
    public ResponseEntity<BenefitCaseResponse> openCase(@Valid @RequestBody OpenCaseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(caseService.openCase(request));
    }

    @PostMapping("/{caseNumber}/supervisor-approve")
    @PreAuthorize("hasAnyRole('SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Supervisor Four-Eyes approval/rejection of high-benefit cases (enforces separation of duties)")
    public ResponseEntity<BenefitCaseResponse> supervisorApprove(
            @PathVariable String caseNumber,
            @Valid @RequestBody SupervisorApprovalRequest request) {
        return ResponseEntity.ok(caseService.supervisorApprove(caseNumber, request));
    }

    @GetMapping("/my-cases")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List Benefit Cases owned by the authenticated citizen")
    public ResponseEntity<PagedResponse<BenefitCaseResponse>> getMyCases(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(caseService.getMyCases(page, size));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "Search and filter Benefit Cases for casework queue")
    public ResponseEntity<PagedResponse<BenefitCaseResponse>> searchCases(
            @RequestParam(required = false) CaseStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(caseService.searchCases(status, page, size));
    }

    @GetMapping("/{caseNumber}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve Benefit Case details by caseNumber")
    public ResponseEntity<BenefitCaseResponse> getCase(@PathVariable String caseNumber) {
        return ResponseEntity.ok(caseService.getCaseByNumber(caseNumber));
    }

    @PatchMapping("/{caseNumber}/status")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Transition Benefit Case status (ACTIVE, SUSPENDED, CLOSED)")
    public ResponseEntity<BenefitCaseResponse> updateStatus(
            @PathVariable String caseNumber,
            @Valid @RequestBody UpdateCaseStatusRequest request) {
        return ResponseEntity.ok(caseService.updateCaseStatus(caseNumber, request));
    }

    @PostMapping("/{caseNumber}/notes")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "Append an immutable case note")
    public ResponseEntity<CaseNoteResponse> addNote(
            @PathVariable String caseNumber,
            @Valid @RequestBody CreateCaseNoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(caseService.addNote(caseNumber, request));
    }

    @GetMapping("/{caseNumber}/notes")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List case notes for a case")
    public ResponseEntity<List<CaseNoteResponse>> getNotes(@PathVariable String caseNumber) {
        return ResponseEntity.ok(caseService.getNotesForCase(caseNumber));
    }
}
