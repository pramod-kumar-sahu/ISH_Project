package com.ish.payment.controller;

import com.ish.payment.dto.request.CreateOverpaymentClaimRequest;
import com.ish.payment.dto.request.RecoupOverpaymentRequest;
import com.ish.payment.dto.response.OverpaymentClaimResponse;
import com.ish.payment.service.OverpaymentService;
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
@RequestMapping("/api/v1/payments/overpayments")
@RequiredArgsConstructor
@Tag(name = "Overpayment Recovery", description = "Overpayment Claims & Statutory Cap EBT Ledger Recoupment")
public class OverpaymentController {

    private final OverpaymentService overpaymentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Establish a new overpayment recovery claim with monthly recoupment cap")
    public ResponseEntity<OverpaymentClaimResponse> createClaim(
            @Valid @RequestBody CreateOverpaymentClaimRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(overpaymentService.createClaim(request));
    }

    @PostMapping("/{claimUuid}/recoup")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Execute capped monthly recoupment debit on EBT ledger")
    public ResponseEntity<OverpaymentClaimResponse> recoup(
            @PathVariable String claimUuid,
            @Valid @RequestBody RecoupOverpaymentRequest request) {
        return ResponseEntity.ok(overpaymentService.executeRecoupment(claimUuid, request));
    }

    @GetMapping("/my-claims")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "View overpayment claims assigned to authenticated citizen")
    public ResponseEntity<List<OverpaymentClaimResponse>> myClaims() {
        return ResponseEntity.ok(overpaymentService.getMyClaims());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "List all overpayment recovery claims")
    public ResponseEntity<List<OverpaymentClaimResponse>> listAll() {
        return ResponseEntity.ok(overpaymentService.listAllClaims());
    }
}
