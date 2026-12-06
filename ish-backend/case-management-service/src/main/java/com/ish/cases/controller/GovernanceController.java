package com.ish.cases.controller;

import com.ish.cases.dto.request.*;
import com.ish.cases.entity.BenefitAppeal;
import com.ish.cases.entity.ComplianceHold;
import com.ish.cases.entity.QaAudit;
import com.ish.cases.entity.SupportTicket;
import com.ish.cases.service.GovernanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Appeals, QA & Support", description = "Fair Hearings, QA Case Sampling, Compliance Holds & Citizen Helpdesk")
public class GovernanceController {

    private final GovernanceService governanceService;

    @PostMapping("/appeals")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "File a Fair Hearing appeal on a case decision")
    public ResponseEntity<BenefitAppeal> fileAppeal(@Valid @RequestBody FileAppealRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.fileAppeal(request));
    }

    @GetMapping("/appeals/my-appeals")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List Fair Hearing appeals filed for authenticated citizen")
    public ResponseEntity<List<BenefitAppeal>> myAppeals() {
        return ResponseEntity.ok(governanceService.getMyAppeals());
    }

    @GetMapping("/appeals")
    @PreAuthorize("hasAnyRole('APPEALS_OFFICER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "List all appeals on Fair Hearing docket")
    public ResponseEntity<List<BenefitAppeal>> listAppeals() {
        return ResponseEntity.ok(governanceService.listAllAppeals());
    }

    @PostMapping("/appeals/{appealUuid}/decide")
    @PreAuthorize("hasAnyRole('APPEALS_OFFICER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Issue independent Hearing Officer appeal decision (enforces impartiality)")
    public ResponseEntity<BenefitAppeal> decideAppeal(
            @PathVariable String appealUuid,
            @Valid @RequestBody DecideAppealRequest request) {
        return ResponseEntity.ok(governanceService.decideAppeal(appealUuid, request));
    }

    @PostMapping("/qa/audits")
    @PreAuthorize("hasAnyRole('QA_AUDITOR','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Record a Quality Assurance case review score and findings")
    public ResponseEntity<QaAudit> recordAudit(@Valid @RequestBody RecordQaAuditRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.recordAudit(request));
    }

    @GetMapping("/qa/audits")
    @PreAuthorize("hasAnyRole('QA_AUDITOR','SUPERVISOR','CASEWORKER','SYS_ADMIN')")
    @Operation(summary = "List QA audit evaluations")
    public ResponseEntity<List<QaAudit>> listAudits() {
        return ResponseEntity.ok(governanceService.listAudits());
    }

    @PostMapping("/qa/compliance-holds")
    @PreAuthorize("hasAnyRole('QA_AUDITOR','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Place a compliance hold and suspend benefit case")
    public ResponseEntity<ComplianceHold> placeHold(@Valid @RequestBody PlaceComplianceHoldRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.placeHold(request));
    }

    @PatchMapping("/qa/compliance-holds/{holdUuid}/release")
    @PreAuthorize("hasAnyRole('QA_AUDITOR','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Release compliance hold and restore case to ACTIVE")
    public ResponseEntity<ComplianceHold> releaseHold(@PathVariable String holdUuid) {
        return ResponseEntity.ok(governanceService.releaseHold(holdUuid));
    }

    @GetMapping("/qa/compliance-holds")
    @PreAuthorize("hasAnyRole('QA_AUDITOR','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "List compliance holds")
    public ResponseEntity<List<ComplianceHold>> listHolds() {
        return ResponseEntity.ok(governanceService.listHolds());
    }

    @PostMapping("/support/tickets")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create citizen support helpdesk ticket")
    public ResponseEntity<SupportTicket> createTicket(@Valid @RequestBody CreateSupportTicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createTicket(request));
    }

    @GetMapping("/support/my-tickets")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List support tickets submitted by authenticated user")
    public ResponseEntity<List<SupportTicket>> myTickets() {
        return ResponseEntity.ok(governanceService.getMyTickets());
    }

    @GetMapping("/support/tickets")
    @PreAuthorize("hasAnyRole('SUPPORT_AGENT','CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "List all support tickets for agent queue")
    public ResponseEntity<List<SupportTicket>> allTickets() {
        return ResponseEntity.ok(governanceService.listAllTickets());
    }

    @PatchMapping("/support/tickets/{ticketUuid}/resolve")
    @PreAuthorize("hasAnyRole('SUPPORT_AGENT','CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Resolve a citizen support ticket")
    public ResponseEntity<SupportTicket> resolveTicket(
            @PathVariable String ticketUuid,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(governanceService.resolveTicket(
                ticketUuid, body.getOrDefault("resolutionNotes", "Resolved by support team.")));
    }
}
